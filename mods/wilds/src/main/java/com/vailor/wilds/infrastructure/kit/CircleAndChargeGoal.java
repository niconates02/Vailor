package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.ChargePattern.Phase;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

/** Fights the way a shark does. Small prey is taken at once; anything bigger is circled first. */
public final class CircleAndChargeGoal extends Goal {
	private static final int LEAVES_WATER_FOR = 60;
	private static final double RADIUS = 7;
	private static final double LUNGE = 6;
	/** Blocks per tick. A sprinting swimmer makes about 0.28. */
	private static final double LUNGE_SPEED = 0.45;
	private final WildAnimal animal;
	private final ChargePattern.Rules rules;
	private final double chargeSpeed;
	private ChargePattern pattern;
	private double angle;
	private int direction = 1;
	private int outOfWater;

	public CircleAndChargeGoal(WildAnimal animal, ChargePattern.Rules rules, double chargeSpeed) {
		this.animal = animal;
		this.rules = rules;
		this.chargeSpeed = chargeSpeed;
		this.pattern = new ChargePattern(rules, true);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Those in a boat are left alone, unless they started it. */
	private boolean isWorthIt(LivingEntity target) {
		return target.isAlive()
				&& (!(target.getRootVehicle() instanceof AbstractBoat) || animal.getLastHurtByMob() == target);
	}

	@Override
	public boolean canUse() {
		LivingEntity target = animal.getTarget();
		return target != null && animal.isInWater() && isWorthIt(target);
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && outOfWater < LEAVES_WATER_FOR;
	}

	@Override
	public void start() {
		LivingEntity target = animal.getTarget();
		boolean small = target.getBbWidth() * target.getBbHeight() < 0.7;
		pattern = new ChargePattern(rules, !small);
		angle = Mth.atan2(animal.getZ() - target.getZ(), animal.getX() - target.getX());
		direction = animal.getRandom().nextBoolean() ? 1 : -1;
		outOfWater = 0;
		animal.setAggressive(true);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = animal.getTarget();
		if (target == null) {
			return;
		}
		outOfWater = target.getRootVehicle().isInWater() ? 0 : outOfWater + 1;
		animal.getLookControl().setLookAt(target, 30, 30);
		if (pattern.phase() == Phase.CHARGING && animal.hurtTime > 0) {
			// A blow in the face turns it away.
			pattern.breakOff();
		}
		Phase phase = pattern.tick();
		if (phase == Phase.CHARGING) {
			if (animal.distanceTo(target) < LUNGE && animal.getSensing().hasLineOfSight(target)) {
				lungeAt(target);
			} else if (animal.tickCount % 5 == 0 || animal.getNavigation().isDone()) {
				animal.getNavigation().moveTo(target, chargeSpeed);
			}
			if (animal.isWithinMeleeAttackRange(target) && animal.getSensing().hasLineOfSight(target)) {
				animal.swingForAttack(InteractionHand.MAIN_HAND);
				animal.doHurtTarget((ServerLevel) animal.level(), target);
				pattern.breakOff();
				animal.getNavigation().stop();
			}
		} else if (animal.tickCount % 8 == 0 || animal.getNavigation().isDone()) {
			boolean away = phase == Phase.VEERING_OFF;
			angle += direction * (away ? 0.15 : 0.3);
			double radius = away ? RADIUS + 3 : RADIUS;
			Vec3 next = target.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
			if (!animal.getNavigation().moveTo(next.x, next.y, next.z, away ? 1.3 : 1.1)) {
				angle += direction * 0.7;
			}
		}
	}

	/** Path-finding turns too wide to hit anything small, so the last blocks are a straight rush. */
	private void lungeAt(LivingEntity target) {
		animal.getNavigation().stop();
		Vec3 way = target.getBoundingBox().getCenter().subtract(animal.getBoundingBox().getCenter()).normalize();
		animal.setDeltaMovement(animal.getDeltaMovement().lerp(way.scale(LUNGE_SPEED), 0.25));
		float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
		animal.setYRot(Mth.approachDegrees(animal.getYRot(), yaw, 25));
	}

	@Override
	public void stop() {
		animal.setAggressive(false);
		animal.getNavigation().stop();
		if (animal.getTarget() != null) {
			animal.giveUp();
		}
	}
}
