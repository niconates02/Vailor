package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/** With nothing to do it goes home, and takes a few steps there now and then. */
public final class StayAboutGoal extends Goal {
	private static final int TRIES_AGAIN_AFTER = 40;
	/** Near the edge of its ground many a spot lies beyond it. */
	private static final int SPOTS = 5;

	private final Golem golem;
	private int nextTry;

	public StayAboutGoal(Golem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (golem.order() != Order.HOME || !golem.isFree() || golem.tickCount < nextTry) {
			return false;
		}
		return isAway() || golem.getRandom().nextInt(reducedTickDelay(golem.strollsEvery())) == 0;
	}

	private boolean isAway() {
		return !golem.home().closerToCenterThan(golem.position(), golem.staysWithin());
	}

	@Override
	public boolean canContinueToUse() {
		return !golem.getNavigation().isDone() && golem.order() == Order.HOME && golem.isFree();
	}

	@Override
	public void start() {
		nextTry = golem.tickCount + TRIES_AGAIN_AFTER;
		BlockPos home = golem.home();
		if (isAway()) {
			golem.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1);
			return;
		}
		for (int i = 0; i < SPOTS && golem.getNavigation().isDone(); i++) {
			Vec3 spot = LandRandomPos.getPos(golem, golem.strollsAsFarAs(), 2);
			if (spot != null && home.closerToCenterThan(spot, golem.staysWithin())) {
				golem.stroll(spot);
			}
		}
	}

	@Override
	public void stop() {
		golem.getNavigation().stop();
	}
}
