package com.vailor.wilds.infrastructure.kit;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;

/**
 * The one door through which our animals come into the biomes. On land each counts twice what its group asks for, because the owner met
 * too few of them, but not where the game itself has next to no animals: there they are half of all as it is.
 */
public final class LandSpawns {
	public static final int TIMES = 2;
	private static final Predicate<BiomeSelectionContext> FEW_OF_THE_GAMES_OWN = BiomeSelectors.includeByKey(Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.DESERT,
			Biomes.BEACH, Biomes.MANGROVE_SWAMP, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);

	private LandSpawns() {
	}

	public static void add(Predicate<BiomeSelectionContext> biomes, MobCategory category, EntityType<?> type, int weight, int fewest, int most) {
		if (category != MobCategory.CREATURE) {
			BiomeModifications.addSpawn(biomes, category, type, weight, fewest, most);
			return;
		}
		BiomeModifications.addSpawn(biomes.and(FEW_OF_THE_GAMES_OWN.negate()), category, type, weight * TIMES, fewest, most);
		BiomeModifications.addSpawn(biomes.and(FEW_OF_THE_GAMES_OWN), category, type, weight, fewest, most);
	}
}
