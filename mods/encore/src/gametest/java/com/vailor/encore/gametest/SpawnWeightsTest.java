package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;

/** Where little else lives, the usual weights would let one creature fill the land. Read from the finished biomes. */
public final class SpawnWeightsTest {
	private static List<Weighted<MobSpawnSettings.SpawnerData>> creatures(GameTestHelper helper, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY).getMobsToSpawn(MobCategory.CREATURE).unwrap();
	}

	/** Exactly once in the list, and with these numbers. */
	private static void expect(GameTestHelper helper, ResourceKey<Biome> biome, EntityType<?> type, int weight, int fewest, int most) {
		var found = creatures(helper, biome).stream().filter(entry -> entry.value().type() == type).toList();
		check(helper, found.size() == 1, type + " stands " + found.size() + " times in " + biome);
		var data = found.getFirst().value();
		check(helper, found.getFirst().weight() == weight && data.count().minInclusive() == fewest && data.count().maxInclusive() == most,
				type + " in " + biome + ": weight " + found.getFirst().weight() + ", " + data.count().minInclusive() + " to " + data.count().maxInclusive());
	}

	@GameTest
	public void barrenBiomesAreNotFilledWithOneCreature(GameTestHelper helper) {
		// The ice belongs to the polar bear.
		for (var ice : List.of(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN)) {
			check(helper, creatures(helper, ice).stream().noneMatch(entry -> entry.value().type() == AnimalContent.PENGUIN), "Penguins in " + ice);
		}
		expect(helper, Biomes.MANGROVE_SWAMP, AnimalContent.CRAB, 1, 2, 4);
		expect(helper, Biomes.MANGROVE_SWAMP, EncoreContent.GREAT_HUNGER, 1, 1, 1);
		// Elsewhere all is as it was.
		expect(helper, Biomes.SNOWY_BEACH, AnimalContent.PENGUIN, 4, 3, 5);
		expect(helper, Biomes.STONY_SHORE, AnimalContent.PENGUIN, 4, 3, 5);
		expect(helper, Biomes.BEACH, AnimalContent.CRAB, 4, 2, 4);
		expect(helper, Biomes.SWAMP, EncoreContent.GREAT_HUNGER, 3, 1, 1);
		for (var biome : List.of(Biomes.MANGROVE_SWAMP)) {
			var types = creatures(helper, biome).stream().map(entry -> entry.value().type()).toList();
			check(helper, types.stream().distinct().count() == types.size(), "Somebody stands twice in " + biome + ": " + types);
		}
		helper.succeed();
	}
}
