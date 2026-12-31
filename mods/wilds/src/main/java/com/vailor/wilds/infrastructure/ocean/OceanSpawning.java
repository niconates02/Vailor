package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/** Where the larger and colder of the sea's animals may appear. */
final class OceanSpawning {
	/** Any shore, ice included, where the game itself lets only polar bears appear. */
	static final SpawnPlacementType ON_SHORE = (level, pos, type) -> Waters.isDryGround(level, pos.below());
	private static final int WHALE_DEPTH = 14;
	private static final int SHALLOW = 12;
	private static final double FAMILIES_APART = 80;

	private OceanSpawning() {
	}

	/** Only where the sea is deep enough for a whale to turn, and rarely even there. */
	static boolean inTheDeep(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (EntitySpawnReason.isSpawner(reason)) {
			return Spawning.inOpenSea(type, level, reason, pos, random);
		}
		return random.nextInt(3) == 0 && isDeep(level, pos) && Spawning.inOpenSea(type, level, reason, pos, random);
	}

	private static boolean isDeep(ServerLevelAccessor level, BlockPos pos) {
		return Waters.isWater(level, pos.below(WHALE_DEPTH)) && Waters.isWater(level, pos.above(3));
	}

	/** As deep, but every try counts: counted in real seas, one in three left it unseen. Never two families together. */
	static boolean overSquid(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return Spawning.inOpenSea(type, level, reason, pos, random) && (EntitySpawnReason.isSpawner(reason) || isDeep(level, pos)
				&& level.getEntitiesOfClass(SpermWhale.class, new AABB(pos).inflate(FAMILIES_APART), whale -> whale.tickCount > 2).isEmpty());
	}

	/** In open sea, but two tries in three fail: the lowest weight is still a lot where few others live. */
	static boolean nowAndThen(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return Spawning.inOpenSea(type, level, reason, pos, random)
				&& (EntitySpawnReason.isSpawner(reason) || random.nextInt(3) == 0);
	}

	/** At sea level, close to the water. Two tries in three fail, for these are often alone in their biome. */
	static boolean onTheShore(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || Math.abs(pos.getY() - level.getSeaLevel()) <= 4
				&& Spawning.isBank(level, pos.below(), 5) && random.nextInt(3) == 0;
	}

	/** In water no deeper than a few blocks, with sand under it. */
	static boolean overShallowSand(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (EntitySpawnReason.isSpawner(reason)) {
			return true;
		}
		BlockPos.MutableBlockPos floor = pos.mutable();
		while (level.getSeaLevel() - floor.getY() <= SHALLOW && Waters.isWater(level, floor)) {
			floor.move(0, -1, 0);
		}
		return level.getBlockState(floor).is(BlockTags.SAND) && random.nextInt(3) == 0;
	}
}
