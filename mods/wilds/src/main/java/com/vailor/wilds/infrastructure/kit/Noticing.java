package com.vailor.wilds.infrastructure.kit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

/** Whether an animal is aware of somebody, by the game's own rule, which sneaking, invisibility and disguises change. */
public final class Noticing {
	private Noticing() {
	}

	/**
	 * Somebody who stands openly is noticed within {@code range}, also through a wall: whether it must
	 * see them is for the caller to ask. Even somebody unseen is noticed within two blocks.
	 */
	public static boolean notices(Mob animal, Entity somebody, double range) {
		if (!(somebody instanceof LivingEntity other) || !(animal.level() instanceof ServerLevel level)) {
			return false;
		}
		// The rule for foes overlooks everybody it may not attack, such as all players on peaceful. Animals still mind those.
		boolean fairGame = animal.canAttack(other) && !animal.isAlliedTo(other);
		TargetingConditions rule = fairGame ? TargetingConditions.forCombat() : TargetingConditions.forNonCombat();
		return rule.range(range).ignoreLineOfSight().test(level, animal, other);
	}

	/** Somebody it has already found near enough, by whatever measure, but who is hidden from it. Never somebody who stands openly. */
	public static boolean overlooks(Mob animal, Entity somebody, double range) {
		return !notices(animal, somebody, Math.max(range, animal.distanceTo(somebody) + 1));
	}
}
