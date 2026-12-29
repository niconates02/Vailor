package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** What tests of animals keep needing. The field is 32 wide, 8 high and 24 deep, with walls. */
public final class Animals {
	public static final String FIELD = "vailor_wilds_test:field";
	public static final int APART = 24;
	/** Beyond the reach of a shark's nose. */
	public static final int FAR_APART = 64;
	public static final String DAY = "vailor_wilds_test:day";
	public static final String NIGHT = "vailor_wilds_test:night";
	public static final String DUSK = "vailor_wilds_test:dusk";

	private Animals() {
	}

	public static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	public static void fill(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
			helper.setBlock(pos, block);
		}
	}

	/** Grass to stand on at height 4, with a pool three deep over x 14 to 29. */
	public static void riverbank(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 1, 3, 29, 3, 20, Blocks.WATER);
	}

	/** Water six deep from wall to wall. */
	public static void sea(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		fill(helper, 0, 1, 0, 31, 6, 23, Blocks.WATER);
	}

	public static <T extends WildAnimal> T spawn(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
		T animal = helper.spawn(type, new Vec3(x, y, z));
		animal.setPersistenceRequired();
		animal.setCarriesEggs(false);
		return animal;
	}

	/** Nothing it can eat will tempt it. */
	public static <T extends WildAnimal> T fed(T animal) {
		animal.setAppetite(new Appetite(Long.MAX_VALUE));
		return animal;
	}

	/** Through the same data a chunk would store. */
	@SuppressWarnings("unchecked")
	public static <T extends WildAnimal> T saveAndLoad(GameTestHelper helper, T animal) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		animal.saveWithoutId(output);
		T loaded = (T) animal.getType().create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
		return loaded;
	}

	public static boolean spawnsIn(GameTestHelper helper, EntityType<?> type, MobCategory category, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		MobSpawnSettings settings = biome.getAttributes()
				.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		return settings.getMobsToSpawn(category).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
	}
}
