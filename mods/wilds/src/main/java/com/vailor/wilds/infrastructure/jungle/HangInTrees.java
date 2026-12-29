package com.vailor.wilds.infrastructure.jungle;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Climbs a tree now and then, and spends the night up there. */
final class HangInTrees extends Goal {
	private static final int CLIMBS_EVERY = 400;
	private static final int LOOKS_FOR_A_BED_EVERY = 80;
	private final Monkey monkey;
	private final TreeClimb climb;
	private int stays;

	HangInTrees(Monkey monkey) {
		this.monkey = monkey;
		this.climb = new TreeClimb(monkey, 1.1);
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	private boolean isFree() {
		return !monkey.isTame() && !monkey.isLeashed() && !monkey.isInLove() && !monkey.isCarrying();
	}

	@Override
	public boolean canUse() {
		int every = monkey.isActiveNow() ? CLIMBS_EVERY : LOOKS_FOR_A_BED_EVERY;
		return isFree() && monkey.getRandom().nextInt(reducedTickDelay(every)) == 0 && climb.begin(10, 3);
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && !climb.hasFailed() && (stays > 0 || !monkey.isActiveNow());
	}

	@Override
	public void start() {
		stays = 300 + monkey.getRandom().nextInt(400);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		climb.tick();
		stays--;
		monkey.setResting(climb.isUp() && !monkey.isActiveNow());
	}

	@Override
	public void stop() {
		monkey.setResting(false);
		monkey.getNavigation().stop();
	}
}
