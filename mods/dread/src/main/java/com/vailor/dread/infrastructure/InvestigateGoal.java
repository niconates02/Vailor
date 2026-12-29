package com.vailor.dread.infrastructure;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Drifts towards a noise, and stops short of it. Whoever is there may then be noticed. */
final class InvestigateGoal extends Goal {
	private static final double SPEED = 0.8;
	private static final double CLOSE_ENOUGH = 4;
	private static final int TICKS_BETWEEN_PATHS = 20;

	private final Tarrier mob;
	private int nextPathIn;

	InvestigateGoal(Tarrier mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return mob.noiseToInvestigate() != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nextPathIn = 0;
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
	}

	@Override
	public void tick() {
		Vec3 noise = mob.noiseToInvestigate();
		if (noise == null) {
			return;
		}
		mob.getLookControl().setLookAt(noise);
		if (mob.position().closerThan(noise, CLOSE_ENOUGH)) {
			mob.getNavigation().stop();
		} else if (--nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(noise.x, noise.y, noise.z, SPEED);
		}
	}
}
