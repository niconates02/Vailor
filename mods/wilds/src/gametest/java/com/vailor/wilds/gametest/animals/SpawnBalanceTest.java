package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.check;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;

/**
 * How common the animals are in the biomes that were balanced by counting. A change here should be a
 * decision, not an accident: count again with {@link SurveyTest} first.
 */
public final class SpawnBalanceTest {
	private static final String BIRCH_FOREST = "boar 3, deer 4, duck 4, owl 2, raccoon 2, skunk 2, snake 2, squirrel 2, woodpecker 2";
	private static final String SAVANNA = "elephant 3, gazelle 6, giraffe 4, hyena 2, lion 3, rhino 1, warthog 4, zebra 8";
	private static final String OLD_GROWTH = "bear 2, deer 6, moose 2, owl 2";

	/** Other groups may add animals of their own; these have to be there with these weights. */
	@GameTest
	public void balancedBiomesKeepTheirAnimals(GameTestHelper helper) {
		expect(helper, "bison 4", Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
		expect(helper, "thrumhorn 4", Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS, Biomes.SAVANNA,
				Biomes.SAVANNA_PLATEAU);
		expect(helper, "deer 1, duck 0, eagle 1, ferret 1, hedgehog 0, snake 0, thrumhorn 2", Biomes.MEADOW);
		expect(helper, SAVANNA, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
		expect(helper, "alligator 2, anaconda 1, capybara 1, gecko 1, heron 1", Biomes.MANGROVE_SWAMP);
		expect(helper, "seal 1, walrus 1", Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
		expect(helper, "anaconda 2", Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.SPARSE_JUNGLE);
		expect(helper, OLD_GROWTH, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
		expect(helper, "moose 3, owl 3", Biomes.SNOWY_TAIGA);
		expect(helper, "bear 2, deer 4", Biomes.WINDSWEPT_FOREST);
		expect(helper, BIRCH_FOREST, Biomes.BIRCH_FOREST, Biomes.DAPPLED_FOREST);
		expect(helper, "deer 1, owl 1", Biomes.CHERRY_GROVE);
		for (ResourceKey<Biome> ice : List.of(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN)) {
			Map<String, Integer> weights = weights(helper, ice);
			int all = weights.values().stream().mapToInt(Integer::intValue).sum();
			check(helper, weights.getOrDefault("minecraft:polar_bear", 0) * 2 >= all, "polar bears are fewer than half in " + ice.identifier().getPath() + ": " + weights);
		}
		Map<String, Integer> mangroves = weights(helper, Biomes.MANGROVE_SWAMP);
		check(helper, mangroves.getOrDefault("minecraft:frog", 0) == 23, "frogs in mangrove swamps: " + mangroves);
		helper.succeed();
	}

	@SafeVarargs
	private static void expect(GameTestHelper helper, String animals, ResourceKey<Biome>... biomes) {
		for (ResourceKey<Biome> biome : biomes) {
			Map<String, Integer> weights = weights(helper, biome);
			for (String animal : List.of(animals.split(", "))) {
				String name = animal.substring(0, animal.indexOf(' '));
				String found = name + " " + weights.getOrDefault("vailor_wilds:" + name, 0);
				check(helper, found.equals(animal), biome.identifier().getPath() + " should have " + animal + ", has " + found);
			}
		}
	}

	private static Map<String, Integer> weights(GameTestHelper helper, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		MobSpawnSettings settings = biome.getAttributes()
				.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		Map<String, Integer> weights = new TreeMap<>();
		settings.getMobsToSpawn(MobCategory.CREATURE).unwrap()
				.forEach(entry -> weights.merge(EntityType.getKey(entry.value().type()).toString(), entry.weight(), Integer::sum));
		return weights;
	}
}
