package com.vailor.wilds.infrastructure.drylife;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Never lets its partner get far. */
final class StayByMateGoal extends Goal {
	private static final double TOO_FAR = 6;
	private static final double CLOSE = 2.5;
	private static final double LOST = 14;
	private final Jackal jackal;
	private @Nullable Jackal mate;

	StayByMateGoal(Jackal jackal) {
		this.jackal = jackal;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (jackal.isLeashed() || jackal.getRandom().nextInt(reducedTickDelay(20)) != 0) {
			return false;
		}
		mate = jackal.mate();
		return mate != null && jackal.distanceTo(mate) > TOO_FAR;
	}

	@Override
	public boolean canContinueToUse() {
		return mate != null && mate.isAlive() && jackal.distanceTo(mate) > CLOSE && !jackal.getNavigation().isDone();
	}

	@Override
	public void start() {
		go();
	}

	private void go() {
		if (mate != null) {
			jackal.getNavigation().moveTo(mate, jackal.distanceTo(mate) > LOST ? 1.3 : 1);
		}
	}

	@Override
	public void tick() {
		if (jackal.getRandom().nextInt(reducedTickDelay(15)) == 0) {
			go();
		}
	}

	@Override
	public void stop() {
		mate = null;
		jackal.getNavigation().stop();
	}
}
