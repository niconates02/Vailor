package com.vailor.core.game;

import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Creatures of one mod that go on {@link Journeys} with a player: which of them, and what is said of one that stays behind. */
public interface Companions<T extends Mob> {
	Class<T> kind();

	/** The player it belongs to. */
	@Nullable UUID owner(T one);

	/** Whether it has been told to go where its owner goes, even if something keeps it just now. */
	boolean follows(T one);

	/** Whether it can leave with its owner this very moment. */
	boolean comesAlong(T one);

	/** Whether even a jump of a few blocks parts it from its owner. Only asked after such a jump. */
	default boolean isCutOff(T one, BlockPos fromOwner) {
		return false;
	}

	/** Whether its owner is to be told of it if they are in another world while its land stays loaded. */
	default boolean isMissed(T one) {
		return follows(one);
	}

	/** Takes it there. In another world it is a new one that arrives, with all that this one has saved. */
	default @Nullable T take(T one, ServerLevel to, Vec3 feet) {
		one.getNavigation().stop();
		// The land there may still be loading. The ticket keeps it, or a second journey soon after would leave the creature behind.
		Entity arrived = one.teleport(new TeleportTransition(to, feet, Vec3.ZERO, one.getYRot(), one.getXRot(), Set.of(), TeleportTransition.PLACE_PORTAL_TICKET));
		if (arrived == null) {
			return null;
		}
		arrived.setPortalCooldown();
		arrived.resetFallDistance();
		return kind().cast(arrived);
	}

	/** @param sameWorld whether its owner is in the same world, and needs no more than the coordinates */
	Component waits(T one, boolean sameWorld);
}
