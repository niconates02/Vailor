package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** The last blocks in one high leap, down onto its prey. */
final class PounceGoal extends Goal {
	private static final double NEAREST = 2;
	private static final double FARTHEST = 4.5;
	private static final double IN_THE_AIR = 7;
	private static final int AGAIN_AFTER = 50;
	private final WildDog dog;
	private int leaptAt = -AGAIN_AFTER;

	PounceGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = dog.getTarget();
		if (target == null || dog.isBaby() || !dog.onGround() || dog.isInWater() || dog.tickCount - leaptAt < AGAIN_AFTER) {
			return false;
		}
		double distance = dog.distanceTo(target);
		return distance > NEAREST && distance < FARTHEST && Math.abs(target.getY() - dog.getY()) < 2 && dog.getSensing().hasLineOfSight(target);
	}

	@Override
	public boolean canContinueToUse() {
		return !dog.onGround() && dog.tickCount - leaptAt < 30;
	}

	@Override
	public void start() {
		LivingEntity target = dog.getTarget();
		leaptAt = dog.tickCount;
		if (target != null) {
			Gestures.set(dog, Gestures.LOW, false);
			dog.getNavigation().stop();
			dog.getLookControl().setLookAt(target, 60, 60);
			Vec3 way = target.position().subtract(dog.position()).scale(1.2 / IN_THE_AIR);
			dog.setDeltaMovement(way.x, 0.45, way.z);
		}
	}
}
