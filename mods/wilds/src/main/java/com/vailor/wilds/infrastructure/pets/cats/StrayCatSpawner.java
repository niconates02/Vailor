package com.vailor.wilds.infrastructure.pets.cats;

import com.vailor.wilds.domain.pets.StrayCats;
import com.vailor.wilds.infrastructure.pets.dogs.StraySpawner;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

/** Now and then a cat of a breed turns up in or near a village that a player is in, beside the game's own. */
public final class StrayCatSpawner {
	private static final int EVERY = 1200;
	/** Not in the same tick as the dogs. */
	private static final int AFTER = 600;
	/** Chunk sections from the houses. */
	private static final int NEAR_VILLAGE = 2;
	private static final int AROUND = 64;

	private StrayCatSpawner() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % EVERY == AFTER) {
				ServerPlayer player = level.getRandomPlayer();
				if (player != null && level.getGameRules().get(GameRules.SPAWN_MOBS)) {
					StraySpawner.placeNear(level, player.blockPosition()).ifPresent(pos -> spawnAt(level, pos));
				}
			}
		});
	}

	/** Whether a stray came. */
	public static boolean spawnAt(ServerLevel level, BlockPos pos) {
		if (!level.isCloseToVillage(pos, NEAR_VILLAGE)) {
			return false;
		}
		List<TamableAnimal> cats = level.getEntitiesOfClass(TamableAnimal.class, new AABB(pos).inflate(AROUND, 32, AROUND),
				animal -> animal instanceof HouseCat || animal instanceof Cat);
		int strays = (int) cats.stream().filter(cat -> cat instanceof HouseCat && !cat.isTame()).count();
		if (!StrayCats.isRoomForOne(strays, cats.size())) {
			return false;
		}
		EntityType<? extends HouseCat> type = HouseCats.cat(StrayCats.breed(level.getBiome(pos).value().getBaseTemperature(),
				level.getRandom().nextFloat()));
		return SpawnPlacements.isSpawnPositionOk(type, level, pos) && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
				&& type.spawn(level, pos, EntitySpawnReason.NATURAL) != null;
	}
}
