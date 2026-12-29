package com.vailor.core.game;

import com.mojang.authlib.GameProfile;
import com.vailor.core.CoreMod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * Whether a creature may change a place, or take what lies there. A tame one may do what its owner may, a wild one what a
 * complete stranger may. Everybody who guards ground is asked: {@link com.vailor.core.published.Sanctuaries}, the world's
 * border, the spawn, and every mod that would refuse a player to break a block there.
 *
 * <p>Asking calls other mods. Ask about the one place a creature is about to choose or to change, never about all it looks at.
 * An instance is what one creature, or one search, has been refused: it does not ask there again for a minute.
 */
public final class LandRights {
	private static final GameProfile STRANGER = new GameProfile(new UUID(0, 0x6C616E64), "wild creature");
	private static final int REMEMBERS_FOR = 1200;
	private static final int MANY = 64;

	private final Map<BlockPos, Long> refusedUntil = new HashMap<>();

	/** Whether the game rule lets creatures change the world, and the place is open to this one. */
	public static boolean mayChange(ServerLevel level, BlockPos pos, @Nullable Entity who) {
		return level.getGameRules().get(GameRules.MOB_GRIEFING) && isOpen(level, pos, who);
	}

	/**
	 * Whether nobody's protection is in the way, whatever the game rule says.
	 *
	 * @param who the creature, or null for one that belongs to nobody
	 */
	public static boolean isOpen(ServerLevel level, BlockPos pos, @Nullable Entity who) {
		if (!level.isLoaded(pos) || CoreMod.sanctuaries().protects(Positions.of(level, pos))) {
			return false;
		}
		UUID ownerId = who instanceof OwnableEntity owned && owned.getOwnerReference() != null ? owned.getOwnerReference().getUUID() : null;
		ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
		if (owner != null && !owner.mayBuild()) {
			return false;
		}
		// Never the owner in person: whoever guards the ground would tell them off for what their pet thinks of.
		FakePlayer standIn = FakePlayer.get(level, ownerId == null ? STRANGER : owner == null ? new GameProfile(ownerId, "owner") : owner.getGameProfile());
		return level.mayInteract(standIn, pos) && PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, standIn, pos, level.getBlockState(pos), level.getBlockEntity(pos));
	}

	/** {@link #isOpen}, asked at most once a minute where the answer was no. */
	public boolean allow(ServerLevel level, BlockPos pos, @Nullable Entity who) {
		if (!level.isLoaded(pos) || wasRefused(level, pos, 0)) {
			return false;
		}
		if (isOpen(level, pos, who)) {
			return true;
		}
		long now = level.getGameTime();
		if (refusedUntil.size() >= MANY) {
			refusedUntil.values().removeIf(end -> end <= now);
		}
		refusedUntil.put(pos.immutable(), now + REMEMBERS_FOR);
		return false;
	}

	/** Whether it was refused there lately, or no further from there than so many blocks. Asks nobody. */
	public boolean wasRefused(Level level, BlockPos pos, int within) {
		if (refusedUntil.isEmpty()) {
			return false;
		}
		long now = level.getGameTime();
		if (within == 0) {
			return refusedUntil.getOrDefault(pos, now) > now;
		}
		return refusedUntil.entrySet().stream().anyMatch(refused -> refused.getValue() > now && refused.getKey().closerThan(pos, within + 0.5));
	}
}
