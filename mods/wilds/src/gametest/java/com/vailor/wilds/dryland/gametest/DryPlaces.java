package com.vailor.wilds.dryland.gametest;

import com.vailor.wilds.WildsMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

/** Finds country of a kind in the test dimension that has natural ground. */
record DryPlaces(ServerLevel level, NoiseBiomeResolver biomes, int west) {
	private static final int HEIGHT = 80;

	static DryPlaces of(GameTestHelper helper) {
		ServerLevel level = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
		return new DryPlaces(level, level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState()), -8000);
	}

	/** Country that no other test looks at, for those that change the ground. */
	DryPlaces farOff() {
		return new DryPlaces(level, biomes, 12000);
	}

	Holder<Biome> at(int x, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(HEIGHT), QuartPos.fromBlock(z));
	}

	/** Whether all country within that many blocks is of this kind. */
	boolean isAll(int x, int z, int around, Predicate<Holder<Biome>> biome) {
		for (int dx = -around; dx <= around; dx += 16) {
			for (int dz = -around; dz <= around; dz += 16) {
				if (!biome.test(at(x + dx, z + dz))) {
					return false;
				}
			}
		}
		return true;
	}

	List<BlockPos> find(int wanted, int around, int apart, Predicate<Holder<Biome>> biome) {
		List<BlockPos> found = new ArrayList<>();
		for (int x = west; x < west + 16000 && found.size() < wanted; x += 48) {
			for (int z = -8000; z < 8000 && found.size() < wanted; z += 48) {
				BlockPos pos = new BlockPos(x, HEIGHT, z);
				if (isAll(x, z, around, biome) && found.stream().allMatch(other -> other.distManhattan(pos) > apart)) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	/** Uses the generator's own dice to find chunks where the rarity rule lets a feature through, without making them. */
	List<BlockPos> chosen(String name, GenerationStep.Decoration step, int wanted, Predicate<Holder<Biome>> biome) {
		var generator = level.getChunkSource().getGenerator();
		PlacedFeature feature = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getValueOrThrow(
				ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, name)));
		int index = FeatureSorter.buildFeaturesPerStep(List.copyOf(generator.getBiomeSource().possibleBiomes()),
				b -> b.value().getGenerationSettings().features(), true).get(step.ordinal()).indexMapping().applyAsInt(feature);
		RarityFilter rarity = (RarityFilter) feature.placement().getFirst();
		PlacementContext context = new PlacementContext(level, generator, Optional.of(feature));
		WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0));
		List<BlockPos> found = new ArrayList<>();
		for (int x = -9600; x < 9600 && found.size() < wanted; x += 16) {
			for (int z = -9600; z < 9600 && found.size() < wanted; z += 16) {
				random.setFeatureSeed(random.setDecorationSeed(level.getSeed(), x, z), index, step.ordinal());
				if (rarity.shouldPlace(context, random, new BlockPos(x, 0, z)) && isAll(x + 8, z + 8, 16, biome)) {
					found.add(new BlockPos(x, 0, z));
				}
			}
		}
		return found;
	}

	/** Makes that chunk and those around it, or what reaches over the border is not there yet. */
	void make(BlockPos chunk) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.getChunk((chunk.getX() >> 4) + dx, (chunk.getZ() >> 4) + dz);
			}
		}
	}
}
