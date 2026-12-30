package com.vailor.stonewake.infrastructure.amethyst;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Walks after an elf, and keeps a polite distance. */
final class FollowElfGoal extends Goal {
	private static final double SETS_OUT_AT = 10;
	private static final double POLITE = 7;
	private static final int PATH_EVERY = 20;

	private final AmethystGolem golem;
	private int nextPath;

	FollowElfGoal(AmethystGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	/** Also while it only stands and looks, or its home would call it back. */
	@Override
	public boolean canUse() {
		return golem.isAtWork() && golem.elf() != null;
	}

	@Override
	public void start() {
		nextPath = 0;
		golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity elf = golem.elf();
		if (elf == null) {
			return;
		}
		double apart = golem.distanceTo(elf);
		if (apart < POLITE) {
			golem.getNavigation().stop();
		} else if (golem.tickCount >= nextPath && (apart > SETS_OUT_AT || golem.getNavigation().isInProgress())) {
			nextPath = golem.tickCount + PATH_EVERY;
			golem.getNavigation().moveTo(elf, apart > 2 * SETS_OUT_AT ? 1.4 : 1.1);
		}
	}

	@Override
	public void stop() {
		golem.getNavigation().stop();
	}
}
