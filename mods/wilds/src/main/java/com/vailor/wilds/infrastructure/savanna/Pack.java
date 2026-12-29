package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What hunters of one kind do together: one quarry at a time, one meal for all, and never a mob against a player. */
final class Pack {
	static final double RANGE = 28;
	private static final int MOST_AGAINST_A_PLAYER = 2;

	private Pack() {
	}

	@SuppressWarnings("unchecked")
	static <T extends WildAnimal> List<T> around(T animal) {
		return (List<T>) animal.level().getEntitiesOfClass(animal.getClass(), animal.getBoundingBox().inflate(RANGE, 10, RANGE),
				e -> e != animal && e.isAlive() && !e.isTame());
	}

	/** The animal the others are already after. */
	static @Nullable LivingEntity quarry(WildAnimal animal) {
		for (WildAnimal kin : around(animal)) {
			LivingEntity target = kin.getTarget();
			if (target != null && !(target instanceof Player) && target.isAlive()) {
				return target;
			}
		}
		return null;
	}

	/**
	 * Whether the others leave this animal free to go for the target. Ask when a target is chosen, never in
	 * canAttack: the game calls that whenever anyone's target is read, which would go round in circles.
	 */
	static boolean agrees(WildAnimal animal, LivingEntity target) {
		if (animal.getTarget() == target) {
			return true;
		}
		if (target instanceof Player) {
			// Two at once are frightening. Five would kill before anyone could run.
			return around(animal).stream().filter(kin -> kin.getTarget() == target).count() < MOST_AGAINST_A_PLAYER;
		}
		LivingEntity quarry = quarry(animal);
		return quarry == null || quarry == target || animal.getLastHurtByMob() == target;
	}

	/** One kill feeds everyone, so a pride takes no more than a single hunter would. */
	static void shareMeal(WildAnimal animal, long hungryAgainAt) {
		for (WildAnimal kin : around(animal)) {
			kin.setAppetite(new Appetite(hungryAgainAt));
			if (!(kin.getTarget() instanceof Player)) {
				kin.setTarget(null);
			}
		}
	}
}
