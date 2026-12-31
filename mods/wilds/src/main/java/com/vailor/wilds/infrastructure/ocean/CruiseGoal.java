package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.ocean.SwimDepth;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How something as large as a whale gets about: it holds a course, feels ahead for ground now and
 * then, and turns in good time. Path-finding would measure its whole body at every step of the way.
 */
final class CruiseGoal extends Goal {
	private static final int FEEL_EVERY = 10;
	private static final double FEEL_AHEAD = 6;
	private static final float TURN = 1.6F;
	private static final double CLIMB = 0.08;
	private final Whale whale;
	private final double speed;
	private float course;
	private int turning = 1;
	private boolean blocked;
	private double height;
	private int untilBreath;
	private int hurried;

	/** @param speed blocks per tick */
	CruiseGoal(Whale whale, double speed) {
		this.whale = whale;
		this.speed = speed;
		this.untilBreath = 200 + whale.getRandom().nextInt(1200);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Goes deep and fast for a while. */
	void hurry() {
		hurried = 300;
		untilBreath = Math.max(untilBreath, 400);
	}

	@Override
	public boolean canUse() {
		return whale.isInWater();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		course = whale.getYRot();
		height = whale.getY();
	}

	@Override
	public void tick() {
		hurried = Math.max(0, hurried - 1);
		untilBreath--;
		if ((whale.tickCount + whale.getId()) % FEEL_EVERY == 0) {
			feelAhead();
		}
		whale.setYRot(Mth.approachDegrees(whale.getYRot(), course, TURN));
		whale.yBodyRot = whale.yHeadRot = whale.getYRot();
		double pace = speed * (blocked ? 0.4 : hurried > 0 ? 2.2 : 1);
		Vec3 ahead = Vec3.directionFromRotation(0, whale.getYRot()).scale(pace);
		double climb = Math.clamp((height - whale.getY()) * 0.03, -CLIMB, CLIMB);
		whale.setDeltaMovement(whale.getDeltaMovement().lerp(new Vec3(ahead.x, climb, ahead.z), 0.25));
		float pitch = (float) (-Mth.atan2(climb, speed) * Mth.RAD_TO_DEG);
		whale.setXRot(Mth.approachDegrees(whale.getXRot(), pitch, 0.8F));
	}

	private void feelAhead() {
		SwimDepth depth = Waters.depth(whale);
		if (untilBreath <= 0) {
			height = depth.breathing();
			if (whale.getY() > height - 0.4) {
				whale.blow();
				untilBreath = 1600 + whale.getRandom().nextInt(800);
			}
		} else {
			height = depth.cruising(hurried > 0 ? 40 : whale.cruisesBelow());
		}

		boolean was = blocked;
		blocked = !isOpen(whale.getYRot());
		if (blocked) {
			if (!was) {
				turning = isOpen(whale.getYRot() + 60) ? 1 : isOpen(whale.getYRot() - 60) ? -1 : turning;
			}
			course = whale.getYRot() + turning * 45;
			return;
		}
		Whale mother = whale.isBaby() ? nearestAdult() : null;
		if (mother != null && whale.distanceTo(mother) > 6) {
			course = (float) (Mth.atan2(mother.getZ() - whale.getZ(), mother.getX() - whale.getX()) * Mth.RAD_TO_DEG) - 90;
			height = mother.getY();
		} else if (whale.getRandom().nextInt(6) == 0) {
			course = whale.getYRot() + whale.getRandom().nextInt(41) - 20;
		}
	}

	/** Room for its whole body a little way off, all of it in water deep enough. */
	private boolean isOpen(float yaw) {
		Vec3 step = Vec3.directionFromRotation(0, yaw).scale(FEEL_AHEAD);
		AABB there = whale.getBoundingBox().deflate(0.1).move(step);
		BlockPos bottom = BlockPos.containing(there.getCenter().x, there.minY, there.getCenter().z);
		if (!whale.level().hasChunkAt(bottom) || !Waters.isWater(whale.level(), bottom)) {
			return false;
		}
		return whale.level().noBlockCollision(whale, there);
	}

	private @Nullable Whale nearestAdult() {
		Whale nearest = null;
		for (Whale other : whale.level().getEntitiesOfClass(Whale.class, whale.getBoundingBox().inflate(32), e -> !e.isBaby() && e.getType() == whale.getType())) {
			if (nearest == null || whale.distanceToSqr(other) < whale.distanceToSqr(nearest)) {
				nearest = other;
			}
		}
		return nearest;
	}
}
