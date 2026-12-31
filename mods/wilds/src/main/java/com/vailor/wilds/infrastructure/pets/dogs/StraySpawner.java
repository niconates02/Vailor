package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Strays;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Now and then a dog without an owner turns up near a village that a player is in, the way cats do. */
public final class StraySpawner {
	private static final int EVERY = 1200;
	private static final int NEAREST = 12;
	private static final int FURTHEST = 32;
	/** Chunk sections from the houses. */
	private static final int NEAR_VILLAGE = 3;
	private static final int AROUND = 80;

	private StraySpawner() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % EVERY == 0) {
				ServerPlayer player = level.getRandomPlayer();
				if (player != null && level.getGameRules().get(GameRules.SPAWN_MOBS)) {
					trySpawnNear(level, player.blockPosition());
				}
			}
		});
	}

	/** One attempt at one place. Most fail, which is what keeps strays rare. */
	public static void trySpawnNear(ServerLevel level, BlockPos near) {
		placeNear(level, near).ifPresent(pos -> spawnAt(level, pos));
	}

	/** Somewhere on the ground around a player, if that is loaded. */
	public static Optional<BlockPos> placeNear(ServerLevel level, BlockPos near) {
		RandomSource random = level.getRandom();
		int x = random.nextIntBetweenInclusive(NEAREST, FURTHEST) * (random.nextBoolean() ? 1 : -1);
		int z = random.nextIntBetweenInclusive(NEAREST, FURTHEST) * (random.nextBoolean() ? 1 : -1);
		BlockPos column = near.offset(x, 0, z);
		return level.hasChunkAt(column) ? Optional.of(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column)) : Optional.empty();
	}

	/** Whether a stray came. */
	public static boolean spawnAt(ServerLevel level, BlockPos pos) {
		if (!level.isCloseToVillage(pos, NEAR_VILLAGE)) {
			return false;
		}
		List<Dog> dogs = level.getEntitiesOfClass(Dog.class, new AABB(pos).inflate(AROUND, 32, AROUND));
		int strays = (int) dogs.stream().filter(dog -> !dog.isTame()).count();
		if (!Strays.isRoomForOne(strays, dogs.size())) {
			return false;
		}
		EntityType<? extends Dog> type = PetAnimals.dog(Strays.breed(level.getBiome(pos).value().getBaseTemperature(),
				level.getRandom().nextFloat()));
		return SpawnPlacements.isSpawnPositionOk(type, level, pos) && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
				&& type.spawn(level, pos, EntitySpawnReason.NATURAL) != null;
	}
}
