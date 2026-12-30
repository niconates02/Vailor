package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.Footing;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Where wild ones turn up, and how rarely. The game's own dice share a biome out between its creatures by weight, and in the
 * Nether nothing else would have a share. So these have dice of their own for each player: one small group, never a second close by.
 */
public final class GremlinSpawning {
	private static final int TRIES_EVERY = 200;
	/** Of so many tries one counts: about once in five minutes, where none are yet. */
	private static final int ONE_IN = 30;
	private static final int PLACES_AT_ONCE = 12;
	private static final int NEAREST = 24;
	private static final int FARTHEST = 44;
	private static final int UP_AND_DOWN = 8;
	private static final double ALONE_WITHIN = 96;
	private static final int MOST = 3;

	private GremlinSpawning() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % TRIES_EVERY == 0) {
				for (ServerPlayer player : level.players()) {
					if (level.getRandom().nextInt(ONE_IN) == 0) {
						turnUpNear(level, player);
					}
				}
			}
		});
	}

	/** Somewhere around a player, if there is a place for them. @return how many came */
	public static int turnUpNear(ServerLevel level, ServerPlayer player) {
		if (player.isSpectator() || !level.getGameRules().get(GameRules.SPAWN_MOBS)
				|| !level.getEntitiesOfClass(Gremlin.class, new AABB(player.blockPosition()).inflate(ALONE_WITHIN), Gremlin::isWild).isEmpty()) {
			return 0;
		}
		RandomSource dice = level.getRandom();
		for (int i = 0; i < PLACES_AT_ONCE; i++) {
			double way = dice.nextDouble() * 2 * Math.PI, far = NEAREST + dice.nextDouble() * (FARTHEST - NEAREST);
			BlockPos place = floor(level, BlockPos.containing(player.getX() + Math.cos(way) * far, player.getY(), player.getZ() + Math.sin(way) * far));
			if (place != null && level.getNearestPlayer(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, NEAREST - 1, false) == null) {
				return groupAt(level, place, 1 + dice.nextInt(MOST));
			}
		}
		return 0;
	}

	/** @return how many found room */
	public static int groupAt(ServerLevel level, BlockPos place, int many) {
		RandomSource dice = level.getRandom();
		int came = 0;
		for (int i = 0; i < many; i++) {
			BlockPos pos = i == 0 ? place : floor(level, place.offset(dice.nextInt(5) - 2, 0, dice.nextInt(5) - 2));
			if (pos != null && GremlinContent.GREMLIN.spawn(level, pos, EntitySpawnReason.NATURAL) != null) {
				came++;
			}
		}
		return came;
	}

	/** The floor nearest to that height, in a biome where they live. */
	private static @Nullable BlockPos floor(ServerLevel level, BlockPos about) {
		if (!level.isLoaded(about) || !level.isPositionEntityTicking(about)) {
			return null;
		}
		for (int i = 0; i <= 2 * UP_AND_DOWN; i++) {
			BlockPos pos = about.above(i % 2 == 0 ? i / 2 : -(i + 1) / 2);
			if (SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, GremlinContent.GREMLIN) && GremlinLands.nativeTo(level.getBiome(pos)) != null
					&& Footing.isSafe(level, pos) && level.noCollision(GremlinContent.GREMLIN.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
				return pos;
			}
		}
		return null;
	}
}
