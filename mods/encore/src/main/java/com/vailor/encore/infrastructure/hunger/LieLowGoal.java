package com.vailor.encore.infrastructure.hunger;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** As long as it is in the ground it does not stir. */
final class LieLowGoal extends Goal {
	private final GreatHunger hunger;

	LieLowGoal(GreatHunger hunger) {
		this.hunger = hunger;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return hunger.isInTheGround() && !hunger.isInWater();
	}

	@Override
	public void start() {
		hunger.getNavigation().stop();
	}
}
