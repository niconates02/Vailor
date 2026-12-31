package com.vailor.wilds.infrastructure.ocean;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** A whale after its prey: swims straight at it, whatever the depth, and snaps it up. Large prey
 * takes several bites. Only ever after what it eats. */
final class SnapUpGoal extends Goal {
	private static final int BITES_EVERY = 20;
	/** Large prey takes longer to get hold of again. */
	private static final int BITES_LARGE_EVERY = 40;
	/** Share of its speed while it wrestles with large prey. */
	private static final double WRESTLES = 0.3;
	private static final double REACH = 1.2;
	/** Its jaws lie well ahead of the box the game gives it, and so does whatever clings to them. */
	private static final double REACH_LARGE = 4.5;
	private static final float TURN = 4;
	private final SpermWhale whale;
	private final double speed;
	private int untilBite;

	/** @param speed blocks per tick */
	SnapUpGoal(SpermWhale whale, double speed) {
		this.whale = whale;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = whale.getTarget();
		return target != null && target.is(whale.prey()) && whale.isInWater() && !whale.isResting();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = whale.getTarget();
		if (target == null) {
			return;
		}
		Vec3 way = target.getBoundingBox().getCenter().subtract(whale.getBoundingBox().getCenter());
		float course = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
		whale.setYRot(Mth.approachDegrees(whale.getYRot(), course, TURN));
		whale.yBodyRot = whale.yHeadRot = whale.getYRot();
		float pitch = (float) Math.clamp(-Mth.atan2(way.y, Math.max(1, way.horizontalDistance())) * Mth.RAD_TO_DEG, -50, 50);
		whale.setXRot(Mth.approachDegrees(whale.getXRot(), pitch, 2));
		boolean large = whale.putsUpAFight(target);
		boolean close = whale.getBoundingBox().inflate(large ? REACH_LARGE : REACH).intersects(target.getBoundingBox());
		whale.setDeltaMovement(whale.getDeltaMovement().lerp(way.normalize().scale(large && close ? speed * WRESTLES : speed), 0.15));
		untilBite--;
		if (untilBite <= 0 && close) {
			if (large && !whale.mayFinish(target)) {
				whale.giveUp();
				return;
			}
			untilBite = large ? BITES_LARGE_EVERY : BITES_EVERY;
			whale.swingForAttack(InteractionHand.MAIN_HAND);
			whale.doHurtTarget((ServerLevel) whale.level(), target);
		}
	}

	@Override
	public void stop() {
		untilBite = 0;
	}
}
