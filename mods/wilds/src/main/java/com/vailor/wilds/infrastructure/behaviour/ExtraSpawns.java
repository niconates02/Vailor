package com.vailor.wilds.infrastructure.behaviour;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

/**
 * Makes an animal commoner in some biomes than in the rest. The weight comes on top of the one the
 * animal has through its {@code spawns_<name>} tag, if that tag holds the biome.
 */
public final class ExtraSpawns {
	private ExtraSpawns() {
	}

	@SafeVarargs
	public static void add(EntityType<?> type, int weight, int fewest, int most, ResourceKey<Biome>... biomes) {
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(biomes), type.getCategory(), type, weight, fewest, most);
	}
}
