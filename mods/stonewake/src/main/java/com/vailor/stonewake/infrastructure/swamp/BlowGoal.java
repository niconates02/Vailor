package com.vailor.stonewake.infrastructure.swamp;

import com.vailor.stonewake.domain.swamp.Blow;
import com.vailor.stonewake.domain.swamp.Mire;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Plods after somebody and stands still to strike. */
final class BlowGoal extends Goal {
	private static final int PATH_EVERY = 10;
	private static final int BETWEEN_BLOWS = 25;

	private final SwampGolem golem;
	private int nextPath;
	private int nextBlow;

	BlowGoal(SwampGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = golem.getTarget();
		return golem.stage() == Mire.Stage.STANDS && (golem.swingTicks() > 0 || target != null && target.isAlive());
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nextPath = 0;
	}

	@Override
	public void tick() {
		LivingEntity target = golem.getTarget();
		if (golem.swingTicks() > 0 || target == null) {
			golem.getNavigation().stop();
			return;
		}
		golem.getLookControl().setLookAt(target);
		double x = target.getX() - golem.getX(), z = target.getZ() - golem.getZ();
		if (Math.hypot(x, z) <= Blow.BEGINS_WITHIN && Math.abs(target.getY() - golem.getY()) < SwampGolem.STRIKES_UP_TO && golem.getSensing().hasLineOfSight(target)) {
			golem.getNavigation().stop();
			if (golem.tickCount >= nextBlow) {
				nextBlow = golem.tickCount + SwampGolem.SWING_TICKS + BETWEEN_BLOWS;
				golem.beginSwing((ServerLevel) golem.level(), (float) Math.toDegrees(Math.atan2(-x, z)));
			}
		} else if (--nextPath <= 0) {
			nextPath = PATH_EVERY;
			golem.getNavigation().moveTo(target, 1);
		}
	}

	@Override
	public void stop() {
		golem.getNavigation().stop();
	}
}
