package com.vailor.wilds.infrastructure.ocean;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Goes after the prey another of the pod has chosen, hungry or not. Never after a player. */
final class JoinTheHuntGoal extends Goal {
	private static final int LOOK_EVERY = 8;
	private final Orca orca;
	private @Nullable LivingEntity prey;

	JoinTheHuntGoal(Orca orca) {
		this.orca = orca;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (orca.isBaby() || orca.isCalm() || orca.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0) {
			return false;
		}
		prey = null;
		for (Orca other : orca.pod()) {
			LivingEntity chosen = other.getTarget();
			if (chosen != null && chosen.is(orca.prey())) {
				prey = chosen;
			}
		}
		return prey != null;
	}

	@Override
	public void start() {
		orca.setTarget(prey);
	}

	@Override
	public boolean canContinueToUse() {
		return prey != null && prey.isAlive() && orca.getTarget() == prey;
	}

	@Override
	public void stop() {
		if (orca.getTarget() == prey) {
			orca.setTarget(null);
		}
		prey = null;
	}
}
