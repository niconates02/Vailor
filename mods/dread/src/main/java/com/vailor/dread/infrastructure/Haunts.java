package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.dread.DreadMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * The rule all horrors share: never two at one player at the same time. Whoever has a player keeps them,
 * and the others look elsewhere until it lets go.
 */
public final class Haunts {
	/** Any horror that is after somebody. */
	public interface Haunter {
		/** Whether this very player is the one it is busy with. One that hides and waits is not busy yet. */
		boolean haunts(ServerPlayer player);
	}

	/** No horror picks anybody from further away than this. */
	private static final double REACH = 48;
	/** The ones that seek a player out leave them this long in peace afterwards: half a day. */
	private static final long PEACE = 12_000;

	/** Outlives its player: who was just killed by one has earned the peace most of all. */
	public static final AttachmentType<Long> SOUGHT_OUT_AT = AttachmentRegistry.create(DreadMod.id("sought_out_at"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	private Haunts() {
	}

	/** Loads this class, which registers the attachment before any player is read. */
	static void register() {
	}

	/** Whether some horror other than {@code asking} is at this player already. */
	public static boolean isTaken(ServerPlayer player, @Nullable Entity asking) {
		return !player.level().getEntities((Entity) player, player.getBoundingBox().inflate(REACH),
				entity -> entity != asking && entity.isAlive() && entity instanceof Haunter other && other.haunts(player)).isEmpty();
	}

	static boolean isInPeace(ServerPlayer player) {
		Long last = player.getAttached(SOUGHT_OUT_AT);
		long now = player.level().getGameTime();
		return last != null && last <= now && now - last < PEACE;
	}

	static void soughtOut(ServerPlayer player) {
		player.setAttached(SOUGHT_OUT_AT, player.level().getGameTime());
	}
}
