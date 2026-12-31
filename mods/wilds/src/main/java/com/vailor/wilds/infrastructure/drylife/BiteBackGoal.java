package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Struck where it cannot or will not run, it snarls, bites once, and is off. */
final class BiteBackGoal extends Goal {
	private static final int SNARLS_FOR = 12;
	private static final int GIVES_UP_AFTER = 60;
	private final WildDog dog;
	private @Nullable LivingEntity culprit;
	private int ticks;

	BiteBackGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		culprit = dog.whomToBite();
		return culprit != null;
	}

	@Override
	public boolean canContinueToUse() {
		return culprit != null && culprit.isAlive() && dog.canAttack(culprit) && ticks < GIVES_UP_AFTER;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		dog.setTarget(null);
		dog.getNavigation().stop();
		dog.makeSound(dog.snarl());
		Gestures.set(dog, Gestures.THREAT, true);
	}

	@Override
	public void tick() {
		if (culprit == null) {
			return;
		}
		dog.getLookControl().setLookAt(culprit, 60, 60);
		if (++ticks < SNARLS_FOR) {
			return;
		}
		if (ticks % 5 == 0) {
			dog.getNavigation().moveTo(culprit, 1.4);
		}
		if (dog.isWithinMeleeAttackRange(culprit)) {
			dog.swingForAttack(InteractionHand.MAIN_HAND);
			dog.doHurtTarget((ServerLevel) dog.level(), culprit);
			culprit = null;
		}
	}

	@Override
	public void stop() {
		dog.hasBitten();
		culprit = null;
		dog.getNavigation().stop();
		Gestures.set(dog, Gestures.THREAT, false);
	}
}
