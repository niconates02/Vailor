package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.domain.Nights;
import com.vailor.dread.domain.Omens;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sends the Cortege, on some nights, over open land past somebody who is out there. */
public final class Processions {
	private static final double SPACING = 128;
	private static final int TRIES = 8;
	/** How far before the player the road begins, how far it is looked at beyond them, and how far to the side it passes. */
	private static final int BEFORE = 40;
	private static final int BEYOND = 24;
	private static final int STEP = 8;
	private static final int NEAREST_SIDE = 9;
	private static final int FURTHEST_SIDE = 16;

	private static final long NEVER = Long.MIN_VALUE / 2;
	/** Public for tests. */
	public static final AttachmentType<Long> PASSED_ON = AttachmentRegistry.create(DreadMod.id("cortege_on_night"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	private Processions() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Processions::tick);
	}

	/** One tick of the game, with all its dice. Public for tests, which roll them more often. */
	public static void tick(MinecraftServer server) {
		if (!server.overworld().getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0 && player.getRandom().nextDouble() < chance(player)) {
				passBy(player);
			}
		}
	}

	private static double chance(ServerPlayer player) {
		ServerLevel level = player.level();
		return HowOften.CORTEGE * Omens.weight(level.isRainingAt(player.blockPosition()), level.getMoonBrightness(player.blockPosition()));
	}

	/** Everything the game would do for a chance that came up, at once. For commands and tests. */
	public static boolean passBy(ServerPlayer player) {
		return mayPass(player) && send(player);
	}

	/** Remembers one. Public for tests, which cannot wait a night. */
	public static void passedOn(ServerPlayer player, long night) {
		player.setAttached(PASSED_ON, night);
	}

	private static boolean mayPass(ServerPlayer player) {
		ServerLevel level = player.level();
		return level.isDarkOutside() && level.getDifficulty() != Difficulty.PEACEFUL
				&& level.getGameRules().get(GameRules.SPAWN_MONSTERS)
				&& player.isAlive() && !player.isSleeping() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
				&& level.canSeeSky(player.blockPosition())
				&& !CoreMod.sanctuaries().protects(Positions.of(player))
				&& !Nights.isTooSoon(player.getAttachedOrElse(PASSED_ON, NEVER), HouseCalls.tonight(level))
				&& !Haunts.isInPeace(player) && !Haunts.isTaken(player, null)
				&& level.getEntitiesOfClass(Cortege.class, player.getBoundingBox().inflate(SPACING)).isEmpty();
	}

	private static boolean send(ServerPlayer player) {
		ServerLevel level = player.level();
		Cortege first = DreadContent.CORTEGE.create(level, EntitySpawnReason.EVENT);
		if (first == null) {
			return false;
		}
		for (int i = 0; i < TRIES; i++) {
			float heading = level.getRandom().nextFloat() * 360;
			int side = level.getRandom().nextIntBetweenInclusive(NEAREST_SIDE, FURTHEST_SIDE) * (level.getRandom().nextBoolean() ? 1 : -1);
			Vec3 past = player.position().add(Vec3.directionFromRotation(0, heading + 90).scale(side));
			Vec3 start = road(level, past, heading);
			// Where nothing moves yet it would stand and wait.
			if (start != null && level.isPositionEntityTicking(BlockPos.containing(start))) {
				first.snapTo(start.x, start.y, start.z, heading, 0);
				first.setOut(heading, past);
				passedOn(player, HouseCalls.tonight(level));
				Haunts.soughtOut(player);
				return level.addFreshEntity(first);
			}
		}
		return false;
	}

	/** Where a road past here begins, if all of it is open land without steep places, water or anything protected. */
	private static @Nullable Vec3 road(ServerLevel level, Vec3 past, float heading) {
		Vec3 way = Vec3.directionFromRotation(0, heading);
		double height = past.y;
		BlockPos feet = null;
		for (int at = BEYOND; at >= -BEFORE; at -= STEP) {
			feet = Cortege.ground(level, past.add(way.scale(at)), height);
			if (feet == null || CoreMod.sanctuaries().protects(Positions.of(level, feet))) {
				return null;
			}
			height = feet.getY();
		}
		return Vec3.atBottomCenterOf(feet);
	}
}
