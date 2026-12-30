package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.domain.Nights;
import com.vailor.dread.infrastructure.Trees.Cover;
import com.vailor.dread.infrastructure.Trees.Tree;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** Sends a wight, on some nights, after somebody who is in a forest. */
public final class Wights {
	/**
	 * Whether players meet them. While this is false none comes by itself, and neither their eggs nor what they leave behind are in the
	 * creative tabs. Nothing else needs to change.
	 */
	public static final boolean RELEASED = false;

	private static final double SPACING = 96;
	private static final int TRIES = 8;
	private static final int NEAREST_START = 24;
	private static final int FURTHEST_START = 32;
	private static final long NEVER = Long.MIN_VALUE / 2;

	private static final AttachmentType<Long> MET_ON = AttachmentRegistry.create(DreadMod.id("wight_on_night"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	private static final AttachmentType<Integer> LAST_LOOK = AttachmentRegistry.create(DreadMod.id("last_wight_look"), builder -> builder.persistent(Codec.INT));

	private Wights() {
	}

	static void register() {
		PetsSeen.register();
		if (RELEASED) {
			ServerTickEvents.END_SERVER_TICK.register(Wights::tick);
			ServerTickEvents.END_SERVER_TICK.register(PetsSeen::tick);
		}
	}

	/** One tick of the game, with all its dice. Public for tests, which roll them more often. */
	public static void tick(MinecraftServer server) {
		if (!server.overworld().getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0 && player.getRandom().nextDouble() < HowOften.WIGHT) {
				sendAfter(player);
			}
		}
	}

	/** Everything the game would do for a chance that came up, at once. For commands and tests. */
	public static boolean sendAfter(ServerPlayer player) {
		return mayCome(player) && send(player);
	}

	/** A number by chance. It and the last one differ also by what is left when both are divided by any number from 2 to 16. */
	static int nextLook(ServerLevel level) {
		ServerLevel keeper = level.getServer().overworld();
		int last = keeper.getAttachedOrElse(LAST_LOOK, 0), look = level.getRandom().nextInt();
		while (isDivisible((long) look - last)) {
			look = level.getRandom().nextInt();
		}
		keeper.setAttached(LAST_LOOK, look);
		return look;
	}

	/** Remembers one. Public for tests, which cannot wait a night. */
	public static void metOn(ServerPlayer player, long night) {
		player.setAttached(MET_ON, night);
	}

	private static boolean isDivisible(long step) {
		return step % 2 == 0 || step % 3 == 0 || step % 5 == 0 || step % 7 == 0 || step % 11 == 0 || step % 13 == 0;
	}

	private static boolean mayCome(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().get(GameRules.SPAWN_MONSTERS)
				&& player.isAlive() && !player.isSleeping() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
				&& !Wight.isSheltered(level, player) && !Trees.isTooBright(level, pos)
				&& !CoreMod.sanctuaries().protects(Positions.of(player))
				&& !Nights.isTooSoon(player.getAttachedOrElse(MET_ON, NEVER), HouseCalls.tonight(level))
				&& !Haunts.isInPeace(player) && !Haunts.isTaken(player, null)
				&& level.getEntitiesOfClass(Wight.class, player.getBoundingBox().inflate(SPACING)).isEmpty();
	}

	/** Behind a tree, where nobody sees it arrive. */
	private static boolean send(ServerPlayer player) {
		ServerLevel level = player.level();
		// Not every wood has room for every kind.
		for (EntityType<Wight> kind : Util.toShuffledList(DreadContent.WIGHTS.stream(), level.getRandom())) {
			Wight wight = kind.create(level, EntitySpawnReason.EVENT);
			if (wight != null && send(player, wight)) {
				return true;
			}
		}
		return false;
	}

	private static boolean send(ServerPlayer player, Wight wight) {
		ServerLevel level = player.level();
		for (int i = 0; i < TRIES; i++) {
			double far = level.getRandom().nextIntBetweenInclusive(NEAREST_START, FURTHEST_START);
			Vec3 there = player.position().add(Vec3.directionFromRotation(0, level.getRandom().nextFloat() * 360).scale(far));
			if (!level.isLoaded(BlockPos.containing(there)) || !level.isPositionEntityTicking(BlockPos.containing(there))) {
				continue;
			}
			Tree tree = Trees.near(level, wight, there, player, false);
			Vec3 start = tree == null ? null : Trees.place(level, wight, tree, player.position(), Cover.HIDDEN);
			if (start != null && !Hideout.isInSight(level, start, wight.getBbHeight())) {
				wight.snapTo(start.x, start.y, start.z, level.getRandom().nextFloat() * 360, 0);
				wight.finalizeSpawn(level, level.getCurrentDifficultyAt(wight.blockPosition()), EntitySpawnReason.EVENT, null);
				wight.stalk(player);
				Haunts.soughtOut(player);
				metOn(player, HouseCalls.tonight(level));
				return level.addFreshEntity(wight);
			}
		}
		return false;
	}
}
