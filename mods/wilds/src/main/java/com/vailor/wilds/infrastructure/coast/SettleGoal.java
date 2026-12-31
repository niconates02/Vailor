package com.vailor.wilds.infrastructure.coast;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Sits down where it stands: all night, and for a bird that likes to, now and then by day. */
final class SettleGoal extends Goal {
	private static final int TIRED_AFTER = 60;
	private static final int DOZES_FOR = 400;
	private final CoastBird bird;
	private final int dozesEvery;
	private int left;

	/** @param dozesEvery ticks between two rests by day, on average, or 0 for none */
	SettleGoal(CoastBird bird, int dozesEvery) {
		this.bird = bird;
		this.dozesEvery = dozesEvery;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFree() {
		return bird.stands() && !bird.isInLove() && bird.getTarget() == null && bird.hurtTime == 0;
	}

	@Override
	public boolean canUse() {
		int patience = !bird.isActiveNow() ? TIRED_AFTER : dozesEvery;
		return patience > 0 && isFree() && bird.getRandom().nextInt(reducedTickDelay(patience)) == 0;
	}

	@Override
	public void start() {
		left = adjustedTickDelay(DOZES_FOR + bird.getRandom().nextInt(DOZES_FOR));
		bird.getNavigation().stop();
		bird.setResting(true);
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && (!bird.isActiveNow() || left > 0 && dozesEvery > 0);
	}

	@Override
	public void tick() {
		left--;
	}

	@Override
	public void stop() {
		bird.setResting(false);
	}
}
