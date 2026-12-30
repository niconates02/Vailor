package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.infrastructure.Golem;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Stands still, whatever happens. */
public final class RestGoal extends Goal {
	private final Golem golem;

	public RestGoal(Golem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return golem.isResting() && golem.isFree();
	}

	@Override
	public void start() {
		golem.getNavigation().stop();
		golem.setTarget(null);
	}
}
