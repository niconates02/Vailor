package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Follows its owner, catching up by teleport like a wolf. The vanilla goal refuses animals that swim. */
final class FollowOwner extends Goal {
	private static final double STARTS = 10;
	private static final double CLOSE_ENOUGH = 3;
	private final WildAnimal animal;
	private final double speed;
	private int untilPath;

	FollowOwner(WildAnimal animal, double speed) {
		this.animal = animal;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFartherThan(double distance) {
		LivingEntity owner = animal.getOwner();
		return owner != null && animal.comesAlong() && !animal.unableToMoveToOwner() && animal.distanceToSqr(owner) > distance * distance;
	}

	@Override
	public boolean canUse() {
		return isFartherThan(STARTS);
	}

	@Override
	public boolean canContinueToUse() {
		return isFartherThan(CLOSE_ENOUGH);
	}

	@Override
	public void start() {
		untilPath = 0;
	}

	@Override
	public void tick() {
		LivingEntity owner = animal.getOwner();
		if (owner == null || --untilPath > 0) {
			return;
		}
		untilPath = adjustedTickDelay(10);
		if (animal.shouldTryTeleportToOwner()) {
			animal.tryToTeleportToOwner();
		} else {
			animal.getLookControl().setLookAt(owner, 10, animal.getMaxHeadXRot());
			animal.getNavigation().moveTo(owner, speed);
		}
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
