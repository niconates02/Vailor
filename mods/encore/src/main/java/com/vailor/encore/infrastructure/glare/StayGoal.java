package com.vailor.encore.infrastructure.glare;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Hovers where it was told to. The game's own goal for this only works with feet on the ground. */
final class StayGoal extends Goal {
	private final Glare glare;

	StayGoal(Glare glare) {
		this.glare = glare;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return glare.isTame() && glare.isOrderedToSit();
	}

	@Override
	public void start() {
		glare.getNavigation().stop();
		glare.setInSittingPose(true);
	}

	@Override
	public void stop() {
		glare.setInSittingPose(false);
	}
}
