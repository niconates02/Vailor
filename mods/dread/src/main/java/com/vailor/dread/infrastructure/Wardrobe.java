package com.vailor.dread.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ServerLevelAccessor;

/** Chooses which animal to pass for in a given place. */
final class Wardrobe {
	private Wardrobe() {
	}

	/** The animals that live in this biome and may be worn. */
	static List<EntityType<?>> localTo(ServerLevel level, BlockPos pos) {
		return localTo(level, pos, WornShape::canWear);
	}

	/** The animals of some sort that live in this biome. */
	static List<EntityType<?>> localTo(ServerLevel level, BlockPos pos, Predicate<EntityType<?>> sort) {
		List<EntityType<?>> found = new ArrayList<>();
		level.getChunkSource().getGenerator().getMobsAt(level, level.structureManager(), MobCategory.CREATURE, pos).unwrap()
				.forEach(entry -> {
					EntityType<?> type = entry.value().type();
					if (sort.test(type) && !found.contains(type)) {
						found.add(type);
					}
				});
		return found;
	}

	/**
	 * A shape with room for it here, best first: another local animal, any other animal where none are
	 * local, and only then the last one again.
	 */
	static Optional<WornShape> choose(ServerLevelAccessor level, BlockPos pos, EntityType<?> last, Predicate<EntityType<?>> fits) {
		RandomSource random = level.getRandom();
		List<EntityType<?>> shapes = localTo(level.getLevel(), pos).stream().filter(fits).toList();
		if (shapes.isEmpty()) {
			shapes = BuiltInRegistries.ENTITY_TYPE.stream().filter(WornShape::canWear).filter(fits).toList();
		}
		List<EntityType<?>> fresh = shapes.stream().filter(type -> type != last).toList();
		return Util.getRandomSafe(fresh.isEmpty() ? shapes : fresh, random).flatMap(type -> asBornHere(level, pos, type));
	}

	/** Lets the game itself decide what such an animal looks like when it is born in this place. */
	private static Optional<WornShape> asBornHere(ServerLevelAccessor level, BlockPos pos, EntityType<?> type) {
		if (type.create(level.getLevel(), EntitySpawnReason.NATURAL) instanceof Mob animal) {
			animal.snapTo(pos, 0, 0);
			animal.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
			return Optional.of(WornShape.of(animal));
		}
		return Optional.empty();
	}
}
