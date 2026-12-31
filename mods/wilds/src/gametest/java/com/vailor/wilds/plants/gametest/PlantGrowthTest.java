package com.vailor.wilds.plants.gametest;

import com.vailor.wilds.plants.infrastructure.BesideBiome;
import com.vailor.wilds.plants.infrastructure.ClimberFeature;
import com.vailor.wilds.plants.infrastructure.PickablePlantBlock;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Runs the real world generation of every plant over a small landscape. */
public final class PlantGrowthTest {
	/** 32 x 8 x 24. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final int WIDTH = 32;
	private static final int DEPTH = 24;
	private static final int MOST_IN_A_PATCH = 45;
	private static final int PATCHES = 3;
	/** Placement picks a spot in the 16 blocks from here, then spreads up to 7 either way. */
	private static final BlockPos ORIGIN = new BlockPos(8, 1, 4);

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static void layer(GameTestHelper helper, int y, Block block) {
		for (int x = 0; x < WIDTH; x++) {
			for (int z = 0; z < DEPTH; z++) {
				boolean edge = x == 0 || z == 0 || x == WIDTH - 1 || z == DEPTH - 1;
				helper.setBlock(new BlockPos(x, y, z), edge && y > 0 ? Blocks.GLASS : block, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static List<BlockPos> find(GameTestHelper helper, Block plant) {
		return BlockPos.betweenClosedStream(new BlockPos(-4, 0, -4), new BlockPos(WIDTH + 4, 7, DEPTH + 4))
				.filter(p -> helper.getBlockState(p).is(plant)).map(BlockPos::immutable).toList();
	}

	/** Grows a few patches of each plant and checks each one. The world's biome does not matter here. */
	private static void grow(GameTestHelper helper, Collection<Block> plants, BlockState cleared) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(26);
		for (Block plant : plants) {
			var id = BuiltInRegistries.BLOCK.getKey(plant);
			PlacedFeature full = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
					.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, id)).value();
			PlacedFeature here = new PlacedFeature(full.feature(),
					full.placement().stream().filter(p -> !(p instanceof BiomeFilter || p instanceof BesideBiome)).toList());
			int patches = 0;
			int total = 0;
			for (int attempt = 0; attempt < 2000 && patches < PATCHES; attempt++) {
				if (!here.place(level, level.getChunkSource().getGenerator(), random, helper.absolutePos(ORIGIN))) {
					continue;
				}
				List<BlockPos> grown = find(helper, plant);
				for (BlockPos pos : grown) {
					BlockState state = helper.getBlockState(pos);
					check(helper, state.canSurvive(level, helper.absolutePos(pos)), id + " cannot live where it grew");
				}
				long roots = grown.stream().map(helper::getBlockState).filter(s -> !s.hasProperty(DoublePlantBlock.HALF)
						|| s.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER).count();
				check(helper, roots <= MOST_IN_A_PATCH, id + " hides the ground: " + roots);
				total += (int) roots;
				patches++;
				grown.reversed().forEach(p -> helper.setBlock(p, helper.getBlockState(p).getFluidState().isEmpty()
						? Blocks.AIR.defaultBlockState() : cleared, Block.UPDATE_CLIENTS));
			}
			check(helper, patches == PATCHES, id + " grew only " + patches + " times");
			check(helper, total >= 2 * PATCHES, id + " is too thin: " + total + " in " + PATCHES + " patches");
		}
	}

	private static List<Block> where(Predicate<Block> test) {
		return WildsPlants.natural().stream().filter(test).toList();
	}

	private static final List<Block> WET = List.of(WildsPlants.CATTAIL, WildsPlants.WATER_LETTUCE, WildsPlants.LOTUS,
			WildsPlants.DUCKWEED, WildsPlants.SARGASSUM, WildsPlants.SEA_LETTUCE, WildsPlants.PONDWEED,
			WildsPlants.AUTUMN_CATTAIL, WildsPlants.RED_DRIFTING_LEAVES, WildsPlants.ORANGE_DRIFTING_LEAVES, WildsPlants.YELLOW_DRIFTING_LEAVES);
	private static final List<Block> BANK = List.of(WildsPlants.CRANBERRY);
	private static final List<Block> CLIMBERS = List.of(WildsPlants.IVY, WildsPlants.HONEYSUCKLE);

	@GameTest(structure = FIELD, skyAccess = true, padding = 16)
	public void landPlantsGrow(GameTestHelper helper) {
		layer(helper, 0, Blocks.GRASS_BLOCK);
		grow(helper, where(p -> !WET.contains(p) && !BANK.contains(p) && !CLIMBERS.contains(p)), Blocks.AIR.defaultBlockState());
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 16)
	public void waterPlantsGrow(GameTestHelper helper) {
		layer(helper, 0, Blocks.DIRT);
		layer(helper, 1, Blocks.WATER);
		grow(helper, WET, Blocks.WATER.defaultBlockState());
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 16)
	public void bankPlantsGrowBesideWaterOnly(GameTestHelper helper) {
		layer(helper, 0, Blocks.DIRT);
		layer(helper, 1, Blocks.GRASS_BLOCK);
		for (int x = 12; x < 16; x++) {
			for (int z = 1; z < DEPTH - 1; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER, Block.UPDATE_CLIENTS);
			}
		}
		grow(helper, BANK, Blocks.AIR.defaultBlockState());

		PlacedFeature feature = helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
				.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, BuiltInRegistries.BLOCK.getKey(WildsPlants.CRANBERRY))).value();
		PlacedFeature here = new PlacedFeature(feature.feature(),
				feature.placement().stream().filter(p -> !(p instanceof BiomeFilter || p instanceof BesideBiome)).toList());
		RandomSource random = RandomSource.create(4);
		for (int i = 0; i < 40; i++) {
			here.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), random, helper.absolutePos(ORIGIN));
		}
		List<BlockPos> grown = find(helper, WildsPlants.CRANBERRY);
		check(helper, grown.size() > 20, "only " + grown.size() + " bushes");
		for (BlockPos pos : grown) {
			check(helper, pos.getX() >= 9 && pos.getX() < 19, "a bush grew far from the water, at " + pos);
			check(helper, helper.getBlockState(pos).getValue(PickablePlantBlock.RIPE), "a wild bush has no berries");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 16)
	public void climbersGrowUpTrunks(GameTestHelper helper) {
		layer(helper, 0, Blocks.GRASS_BLOCK);
		for (int x = 2; x < WIDTH; x += 4) {
			for (int z = 2; z < DEPTH; z += 4) {
				for (int y = 1; y < 7; y++) {
					helper.setBlock(x, y, z, Blocks.OAK_LOG);
				}
			}
		}
		grow(helper, CLIMBERS, Blocks.AIR.defaultBlockState());

		helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(2, 1, 2));
		new ClimberFeature(WildsPlants.IVY, 16, 6).place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(),
				RandomSource.create(1), helper.absolutePos(new BlockPos(16, 1, 12)));
		int tallest = find(helper, WildsPlants.IVY).stream().mapToInt(BlockPos::getY).max().orElse(0);
		check(helper, tallest >= 4, "ivy only reached " + tallest);
		helper.succeed();
	}
}
