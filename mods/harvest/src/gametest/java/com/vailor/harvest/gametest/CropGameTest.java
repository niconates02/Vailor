package com.vailor.harvest.gametest;

import static com.vailor.harvest.gametest.HarvestGameTest.CROP;
import static com.vailor.harvest.gametest.HarvestGameTest.SOIL;
import static com.vailor.harvest.gametest.HarvestGameTest.assertFertility;
import static com.vailor.harvest.gametest.HarvestGameTest.farm;
import static com.vailor.harvest.gametest.HarvestGameTest.survivor;
import static com.vailor.harvest.gametest.HarvestGameTest.use;

import com.vailor.harvest.domain.crop.CropKind;
import com.vailor.harvest.infrastructure.HarvestContent;
import com.vailor.harvest.infrastructure.crop.CropContent;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The six field crops in a real world. */
public final class CropGameTest {
	private static final Map<FieldCropBlock, Item> SEEDS = Map.of(
			CropContent.ONION_CROP, CropContent.ONION, CropContent.CABBAGE_CROP, CropContent.CABBAGE_SEEDS,
			CropContent.TOMATO_CROP, CropContent.TOMATO_SEEDS, CropContent.CHILLI_CROP, CropContent.CHILLI_SEEDS,
			CropContent.CORN_CROP, CropContent.CORN_KERNELS);

	@GameTest
	public void everyCropPlantsGrowsAndPaysTheSoilItsOwnPrice(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		SEEDS.forEach((crop, seed) -> {
			farm(helper);
			use(helper, player, seed, SOIL);
			helper.assertBlockPresent(crop, CROP);
			for (int i = 0; i < 6000; i++) {
				helper.randomTick(CROP);
			}
			helper.assertTrue(helper.getBlockState(CROP).getValue(FieldCropBlock.AGE) == CropKind.RIPE_AGE, crop + " never ripened");
			int before = points(helper);
			helper.getLevel().destroyBlock(helper.absolutePos(CROP), true);
			helper.assertItemEntityPresent(crop.produce());
			helper.assertItemEntityPresent(seed);
			assertFertility(helper, Math.max(0, before - crop.kind().soilCost()));
			helper.killAllEntities();
			helper.setBlock(SOIL, Blocks.AIR);
		});
		helper.succeed();
	}

	@GameTest
	public void riceStandsInWaterOneDeepAndLeavesTheWaterBehind(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pond(helper);
		// A player aims at the bed through the water.
		use(helper, player, CropContent.RICE, SOIL);
		helper.assertBlockPresent(CropContent.RICE_CROP, CROP);
		helper.assertTrue(helper.getBlockState(CROP).getFluidState().isSource(), "rice stands in water");
		helper.setBlock(CROP, ripe(CropContent.RICE_CROP));
		helper.getLevel().destroyBlock(helper.absolutePos(CROP), true);
		helper.assertBlockPresent(Blocks.WATER, CROP);
		assertFertility(helper, 60 - CropKind.RICE.soilCost());
		helper.assertItemEntityPresent(CropContent.RICE);

		helper.setBlock(CROP.above(), Blocks.WATER);
		use(helper, player, CropContent.RICE, SOIL);
		helper.assertBlockPresent(Blocks.WATER, CROP);
		helper.succeed();
	}

	@GameTest
	public void pickingTomatoesLeavesThePlantAndUsesSoilOnce(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		helper.setBlock(CROP, ripe(CropContent.TOMATO_CROP));
		use(helper, player, Items.STICK, CROP);
		helper.assertBlockProperty(CROP, FieldCropBlock.AGE, CropKind.PICKED_AGE);
		helper.assertItemEntityCountIs(CropContent.TOMATO, CROP, 2.0, 3);
		assertFertility(helper, 60 - CropKind.TOMATO.soilCost());
		use(helper, player, Items.STICK, CROP);
		helper.assertItemEntityCountIs(CropContent.TOMATO, CROP, 2.0, 3);
		assertFertility(helper, 60 - CropKind.TOMATO.soilCost());
		helper.succeed();
	}

	@GameTest
	public void boneMealGrowsOneStageAndIsNotWastedOnRipePlants(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		for (FieldCropBlock crop : SEEDS.keySet()) {
			helper.setBlock(CROP, crop);
			for (int age = 1; age <= CropKind.RIPE_AGE; age++) {
				use(helper, player, Items.BONE_MEAL, CROP);
				helper.assertBlockProperty(CROP, FieldCropBlock.AGE, age);
			}
			helper.setBlock(CROP, ripe(CropContent.ONION_CROP));
			use(helper, player, Items.BONE_MEAL, CROP);
			helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "bone meal kept");
			assertFertility(helper, 60);
		}
		helper.succeed();
	}

	@GameTest
	public void explosionsUseTheSoilOnce(GameTestHelper helper) {
		farm(helper);
		helper.setBlock(CROP, ripe(CropContent.CORN_CROP));
		Vec3 centre = helper.absoluteVec(Vec3.atCenterOf(CROP.above()));
		helper.getLevel().explode(null, centre.x, centre.y, centre.z, 1.0F, Level.ExplosionInteraction.TNT);
		helper.assertBlockNotPresent(CropContent.CORN_CROP, CROP);
		assertFertility(helper, 60 - CropKind.CORN.soilCost());
		helper.succeed();
	}

	@GameTest
	public void pistonsUseTheSoilOnce(GameTestHelper helper) {
		farm(helper);
		helper.setBlock(CROP, ripe(CropContent.CORN_CROP));
		BlockPos piston = CROP.west();
		helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
		helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(10, () -> {
			helper.assertBlockNotPresent(CropContent.CORN_CROP, CROP);
			helper.assertItemEntityPresent(CropContent.CORN);
			assertFertility(helper, 60 - CropKind.CORN.soilCost());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void waterUsesTheSoilOnce(GameTestHelper helper) {
		for (Block plant : List.of(HarvestContent.WICKROOT_CROP, CropContent.ONION_CROP, CropContent.TOMATO_CROP, CropContent.WILD_CORN)) {
			helper.assertTrue(plant.defaultBlockState().is(BlockTags.WASHED_AWAY_BY_FLUIDS), "water flows around " + plant);
		}
		farm(helper);
		helper.setBlock(CROP, ripe(CropContent.CORN_CROP));
		helper.setBlock(CROP.above(), Blocks.WATER);
		helper.runAfterDelay(20, () -> {
			helper.assertBlockNotPresent(CropContent.CORN_CROP, CROP);
			helper.assertItemEntityPresent(CropContent.CORN);
			assertFertility(helper, 60 - CropKind.CORN.soilCost());
			helper.succeed();
		});
	}

	@GameTest
	public void chilliGrowsFasterInHotCountry(GameTestHelper helper) {
		farm(helper);
		int cool = ticksToRipen(helper, Biomes.TAIGA);
		int hot = ticksToRipen(helper, Biomes.DESERT);
		helper.assertTrue(hot * 2 < cool, "hot " + hot + ", cool " + cool);
		helper.succeed();
	}

	/** Total over many plants, so chance evens out. */
	private static int ticksToRipen(GameTestHelper helper, ResourceKey<Biome> biome) {
		helper.setBiome(biome);
		int ticks = 0;
		for (int plant = 0; plant < 40; plant++) {
			helper.setBlock(CROP, CropContent.CHILLI_CROP);
			while (helper.getBlockState(CROP).getValue(FieldCropBlock.AGE) < CropKind.RIPE_AGE) {
				helper.randomTick(CROP);
				ticks++;
			}
			helper.setBlock(CROP, Blocks.AIR);
		}
		return ticks;
	}

	static void pond(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(SOIL.offset(-1, 0, -1), SOIL.offset(1, 1, 1))) {
			helper.setBlock(pos, Blocks.DIRT);
		}
		helper.setBlock(CROP, Blocks.WATER);
	}

	static BlockState ripe(Block crop) {
		return crop.defaultBlockState().setValue(FieldCropBlock.AGE, CropKind.RIPE_AGE);
	}

	private static int points(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		return com.vailor.harvest.application.TendSoil.inspect(
				com.vailor.harvest.infrastructure.SoilStorage.plot(level, helper.absolutePos(SOIL))).points();
	}
}
