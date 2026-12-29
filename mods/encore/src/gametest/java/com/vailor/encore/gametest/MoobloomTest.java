package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.moobloom.FlowerTrail;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MoobloomTest {
	private static Moobloom onGrass(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Moobloom moobloom = helper.spawn(EncoreContent.MOOBLOOM, new Vec3(3.5, 1, 3.5));
		moobloom.setPersistenceRequired();
		return moobloom;
	}

	private static int flowers(GameTestHelper helper) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(-4, 1, -4, 11, 1, 11)) {
			found += helper.getBlockState(pos).is(Blocks.DANDELION) ? 1 : 0;
		}
		return found;
	}

	@GameTest
	public void bucketsAndBowlsAreFilled(GameTestHelper helper) {
		Moobloom moobloom = onGrass(helper);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.BUCKET));
		Scene.use(player, moobloom);
		check(helper, player.getMainHandItem().is(Items.MILK_BUCKET), "No milk");
		Scene.hold(player, new ItemStack(Items.BOWL));
		Scene.use(player, moobloom);
		ItemStack stew = player.getMainHandItem();
		check(helper, stew.is(Items.SUSPICIOUS_STEW) && stew.has(DataComponents.SUSPICIOUS_STEW_EFFECTS), "No flower stew");
		player.leave();
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void shearedItIsACow(GameTestHelper helper) {
		Moobloom moobloom = onGrass(helper);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.SHEARS));
		Scene.use(player, moobloom);
		check(helper, moobloom.isRemoved() && helper.getEntities(EntityTypes.COW).size() == 1, "No cow left");
		int flowers = helper.getEntities(EntityTypes.ITEM).stream().filter(item -> item.getItem().is(Items.DANDELION)).mapToInt(item -> item.getItem().getCount()).sum();
		check(helper, flowers == 5, flowers + " flowers");
		check(helper, player.getMainHandItem().getDamageValue() == 1, "Shears wear down");
		player.leave();
		helper.succeed();
	}

	private static void readyToBloom(Moobloom moobloom) {
		moobloom.trail().pass(FlowerTrail.TICKS_BETWEEN, FlowerTrail.BLOCKS_BETWEEN);
	}

	@GameTest(padding = 12, environment = Scene.DAY, maxTicks = 200)
	public void itLeavesOneFlower(GameTestHelper helper) {
		Moobloom moobloom = onGrass(helper);
		readyToBloom(moobloom);
		helper.runAfterDelay(80, () -> {
			check(helper, flowers(helper) == 1, flowers(helper) + " flowers instead of one");
			check(helper, !moobloom.trail().isReady(), "It should start over");
			helper.succeed();
		});
	}

	@GameTest(padding = 12, environment = "vailor_encore_test:no_griefing", maxTicks = 200)
	public void withoutGriefingItLeavesNone(GameTestHelper helper) {
		readyToBloom(onGrass(helper));
		helper.runAfterDelay(80, () -> {
			check(helper, flowers(helper) == 0, "It planted a flower");
			helper.succeed();
		});
	}

	@GameTest(padding = 24, maxTicks = 200)
	public void onProtectedGroundItLeavesNone(GameTestHelper helper) {
		Scene.protect(helper);
		readyToBloom(onGrass(helper));
		helper.runAfterDelay(80, () -> {
			check(helper, flowers(helper) == 0, "It planted a flower");
			helper.succeed();
		});
	}

	@GameTest(padding = 24, environment = Scene.DAY, maxTicks = 1500)
	public void beesTakeItForAFlower(GameTestHelper helper) {
		onGrass(helper);
		Bee bee = helper.spawn(EntityTypes.BEE, new Vec3(1.5, 3, 1.5));
		bee.setPersistenceRequired();
		helper.succeedWhen(() -> check(helper, bee.hasNectar(), "The bee found no nectar"));
	}

	@GameTest(maxTicks = 200)
	public void youngOnesKeepTheirBudsAndTheirKind(GameTestHelper helper) {
		Moobloom moobloom = onGrass(helper);
		check(helper, moobloom.getBreedOffspring(helper.getLevel(), moobloom) instanceof Moobloom, "Its young is something else");
		moobloom.setBaby(true);
		check(helper, !moobloom.isInBloom() && !moobloom.readyForShearing(), "A calf has no flowers");
		readyToBloom(moobloom);
		Moobloom loaded = Scene.saveAndLoad(helper, moobloom);
		check(helper, loaded.isBaby() && loaded.trail().isReady(), "Age or trail forgotten");
		helper.succeed();
	}

	@GameTest(environment = Scene.DAY, skyAccess = true, padding = 60, maxTicks = 200)
	public void itLivesInFlowerForestsAFewAtATime(GameTestHelper helper) {
		check(helper, Scene.spawnsIn(helper, EncoreContent.MOOBLOOM, MobCategory.CREATURE, Biomes.FLOWER_FOREST), "Not in flower forests");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.MOOBLOOM, MobCategory.CREATURE, Biomes.PLAINS), "Not only in flower forests");
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		BlockPos spot = helper.absolutePos(new BlockPos(3, 1, 3));
		helper.runAfterDelay(20, () -> {
			check(helper, mayAppear(helper, spot), "It cannot appear on sunny grass");
			for (int i = 0; i < 4; i++) {
				helper.spawn(EncoreContent.MOOBLOOM, new Vec3(1 + i * 1.5, 1, 6));
			}
			check(helper, !mayAppear(helper, spot), "There is no end to them");
			helper.succeed();
		});
	}

	private static boolean mayAppear(GameTestHelper helper, BlockPos spot) {
		return SpawnPlacements.checkSpawnRules(EncoreContent.MOOBLOOM, helper.getLevel(), EntitySpawnReason.NATURAL, spot, helper.getLevel().getRandom());
	}
}
