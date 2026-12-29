package com.vailor.wilds.infrastructure.kit;

import java.util.function.Predicate;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/** Reasons to attack that are not hunger. For striking back use the vanilla HurtByTargetGoal. */
public final class Attacks {
	private Attacks() {
	}

	/**
	 * Goes for the nearest visible player that matches, within the follow range. Never a creative or
	 * spectating player, one offering its food, or anyone while it is calming down, young or tame.
	 */
	public static NearestAttackableTargetGoal<Player> players(WildAnimal animal, Predicate<Player> when) {
		return new NearestAttackableTargetGoal<>(animal, Player.class, 10, true, false, (target, level) ->
				target instanceof Player player && !animal.isCalm() && !animal.isBaby() && !animal.isTame()
						&& !player.isCreative() && !player.isHolding(animal::isFood) && when.test(player));
	}

	/** Someone too close to its eggs. */
	public static boolean threatensNest(WildAnimal animal, Player player, double within) {
		return animal.nest() != null && animal.nest().closerToCenterThan(player.position(), within);
	}
}
