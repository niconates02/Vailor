package com.vailor.wilds.plants.gametest;

import com.vailor.wilds.plants.infrastructure.WildsPlants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes real chunks of the dappled forest and its rivers, and of a river elsewhere, and looks at what grew. */
public final class PlantDappledTest {
	private static final Logger LOG = LoggerFactory.getLogger("Plants");
	private static final int PLACES = 4;
	/** Chunks to each side of the middle one. */
	private static final int AROUND = 2;
	/** The reach of the rule, plus how far a patch spreads. */
	private static final int NEAR = 32 + 8;
	private static final List<Block> BY_THE_WATER = List.of(WildsPlants.AUTUMN_CATTAIL, WildsPlants.CRANBERRY,
			WildsPlants.RED_DRIFTING_LEAVES, WildsPlants.ORANGE_DRIFTING_LEAVES, WildsPlants.YELLOW_DRIFTING_LEAVES);

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	@GameTest(maxTicks = 1200)
	public void autumnPlantsKeepToTheDappledForestAndItsRivers(GameTestHelper helper) {
		ServerLevel real = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
		NoiseBiomeResolver biomes = real.getChunkSource().getGenerator().getBiomeSource()
				.createUncachedResolver(real.getChunkSource().randomState());

		Map<String, Integer> inForest = new TreeMap<>();
		Map<String, Integer> inRiver = new TreeMap<>();
		List<BlockPos> places = rivers(real, biomes, true);
		check(helper, places.size() == PLACES, "only " + places.size() + " rivers through a dappled forest");
		for (BlockPos place : places) {
			grown(real, place).forEach((pos, state) -> {
				String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
				check(helper, isNear(biomes, pos, NEAR), name + " grew far from the forest, at " + pos);
				check(helper, state.canSurvive(real, pos), name + " cannot live where it grew, at " + pos);
				(real.getBiome(pos).is(Biomes.RIVER) ? inRiver : inForest).merge(name, 1, Integer::sum);
			});
		}
		LOG.info("PLANTS in {} chunks at {}: in the forest {}, in its rivers {}", PLACES * (2 * AROUND + 1) * (2 * AROUND + 1), places, inForest, inRiver);
		check(helper, inForest.getOrDefault("autumn_fern", 0) > 0, "no ferns");
		check(helper, inRiver.getOrDefault("autumn_fern", 0) == 0, "ferns in the river");
		for (Block plant : BY_THE_WATER) {
			String name = BuiltInRegistries.BLOCK.getKey(plant).getPath();
			check(helper, inRiver.getOrDefault(name, 0) > 0, "no " + name + " in the rivers");
		}

		for (BlockPos place : rivers(real, biomes, false)) {
			check(helper, grown(real, place).isEmpty(), "autumn plants in a river without a dappled forest, at " + place);
		}
		helper.succeed();
	}

	/** Rivers that run through the forest, or ones with none of it for a long way round. */
	private static List<BlockPos> rivers(ServerLevel level, NoiseBiomeResolver biomes, boolean dappled) {
		List<BlockPos> found = new ArrayList<>();
		for (int x = -8000; x < 8000 && found.size() < PLACES; x += 32) {
			for (int z = -8000; z < 8000 && found.size() < PLACES; z += 32) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				if (is(biomes, x, z, Biomes.RIVER) && isNear(biomes, pos, dappled ? 16 : 160) == dappled
						&& found.stream().allMatch(other -> other.distManhattan(pos) > 500)) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	private static boolean isNear(NoiseBiomeResolver biomes, BlockPos pos, int reach) {
		for (int dx = -reach; dx <= reach; dx += 4) {
			for (int dz = -reach; dz <= reach; dz += 4) {
				if (is(biomes, pos.getX() + dx, pos.getZ() + dz, Biomes.DAPPLED_FOREST)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean is(NoiseBiomeResolver biomes, int x, int z, ResourceKey<Biome> biome) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(63), QuartPos.fromBlock(z)).is(biome);
	}

	private static Map<BlockPos, BlockState> grown(ServerLevel level, BlockPos middle) {
		Map<BlockPos, BlockState> found = new TreeMap<>();
		int reach = 16 * AROUND;
		for (int x = (middle.getX() >> 4 << 4) - reach; x < (middle.getX() >> 4 << 4) + 16 + reach; x++) {
			for (int z = (middle.getZ() >> 4 << 4) - reach; z < (middle.getZ() >> 4 << 4) + 16 + reach; z++) {
				var chunk = level.getChunk(x >> 4, z >> 4);
				for (int y = level.getSeaLevel() - 12; y < level.getSeaLevel() + 60; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = chunk.getBlockState(pos);
					boolean top = state.hasProperty(DoublePlantBlock.HALF) && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
					if (!top && (state.is(WildsPlants.AUTUMN_FERN) || BY_THE_WATER.stream().anyMatch(state::is))) {
						found.put(pos, state);
					}
				}
			}
		}
		return found;
	}
}
