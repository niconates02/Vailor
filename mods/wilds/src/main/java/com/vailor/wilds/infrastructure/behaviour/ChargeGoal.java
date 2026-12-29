package com.vailor.wilds.infrastructure.behaviour;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.ChargePattern.Phase;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Warns, runs in a straight line at where its target stood, then catches its breath. The direction is
 * fixed as the run begins, so a step aside is enough to be missed.
 */
public final class ChargeGoal extends Goal {
	private static final double STARTS_WITHIN = 18;
	/** Blocks it runs on past the place its target stood. */
	private static final double OVERRUN = 5;
	private static final double BLUFF_STOPS_AT = 3.5;
	private static final double TOUCH = 0.35;
	private static final int DEEPEST_STEP = 3;

	/** What the animal decides about its charges. */
	public interface Temper {
		SoundEvent warning();

		/** Asked as the run would begin. False, and the target is forgotten. */
		default boolean stillMeansIt(LivingEntity target) {
			return true;
		}

		/** A bluff stops short. Asked as the run begins. */
		default boolean isBluffing(LivingEntity target) {
			return false;
		}

		/** After every run, once it has its breath back. */
		void afterwards(LivingEntity target);
	}

	private final WildAnimal animal;
	private final ChargePattern.Rules rules;
	private final double speed;
	private final Temper temper;
	private final BooleanSupplier allowed;
	private ChargePattern pattern;
	private Phase last;
	private Vec3 from = Vec3.ZERO;
	private Vec3 heading = Vec3.ZERO;
	private double length;
	private boolean bluff;
	private int running;

	/** @param rules ticks of warning, of running at most, and of rest */
	public ChargeGoal(WildAnimal animal, ChargePattern.Rules rules, double speed, Temper temper, BooleanSupplier allowed) {
		this.animal = animal;
		this.rules = rules;
		this.speed = speed;
		this.temper = temper;
		this.allowed = allowed;
		this.pattern = new ChargePattern(rules, true);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = animal.getTarget();
		return target != null && target.isAlive() && allowed.getAsBoolean() && !animal.isVehicle() && !animal.isInWater()
				&& animal.distanceTo(target) < STARTS_WITHIN;
	}

	@Override
	public boolean canContinueToUse() {
		return animal.getTarget() != null && animal.getTarget().isAlive() && !animal.isVehicle() && !animal.isInWater();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		pattern = new ChargePattern(rules, true);
		last = null;
		animal.setResting(false);
	}

	@Override
	public void tick() {
		LivingEntity target = animal.getTarget();
		if (target == null) {
			return;
		}
		Phase phase = pattern.tick();
		if (phase != last) {
			if (last == Phase.VEERING_OFF) {
				last = null;
				temper.afterwards(target);
				if (animal.getTarget() == null) {
					return;
				}
			}
			if (!begin(phase, target)) {
				return;
			}
			last = phase;
		}
		switch (phase) {
			case CIRCLING -> {
				animal.getLookControl().setLookAt(target, 30, 30);
				animal.setYRot(Mth.rotLerp(0.2F, animal.getYRot(), bearing(target)));
			}
			case CHARGING -> run(target);
			case VEERING_OFF -> animal.getNavigation().stop();
		}
	}

	private float bearing(LivingEntity target) {
		Vec3 to = target.position().subtract(animal.position());
		return (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
	}

	/** False if the charge is off. */
	private boolean begin(Phase phase, LivingEntity target) {
		animal.getNavigation().stop();
		Gestures.set(animal, Gestures.THREAT, phase != Phase.VEERING_OFF);
		switch (phase) {
			case CIRCLING -> animal.makeSound(temper.warning());
			case CHARGING -> {
				if (!temper.stillMeansIt(target)) {
					animal.setTarget(null);
					return false;
				}
				from = animal.position();
				Vec3 to = target.position().subtract(from).multiply(1, 0, 1);
				heading = to.lengthSqr() < 1e-4 ? animal.getForward().multiply(1, 0, 1).normalize() : to.normalize();
				length = to.length() + OVERRUN;
				bluff = temper.isBluffing(target);
				running = 0;
			}
			case VEERING_OFF -> { }
		}
		return true;
	}

	private void run(LivingEntity target) {
		running++;
		Vec3 ahead = animal.position().add(heading.scale(4));
		animal.getMoveControl().setWantedPosition(ahead.x, animal.getY(), ahead.z, speed);
		if (bluff ? animal.distanceTo(target) < BLUFF_STOPS_AT + animal.getBbWidth() / 2 : touches(target)) {
			if (!bluff) {
				animal.swingForAttack(InteractionHand.MAIN_HAND);
				animal.doHurtTarget((ServerLevel) animal.level(), target);
			}
			stopRunning();
		} else if (animal.position().subtract(from).dot(heading) > length || running > 5 && animal.horizontalCollision
				|| isDropAhead()) {
			stopRunning();
		}
	}

	private boolean touches(LivingEntity target) {
		return animal.getBoundingBox().inflate(TOUCH, 0, TOUCH).intersects(target.getBoundingBox());
	}

	/** Ran far enough, hit something solid, or came to an edge. */
	private void stopRunning() {
		pattern.breakOff();
		last = Phase.VEERING_OFF;
		Gestures.set(animal, Gestures.THREAT, false);
		animal.getMoveControl().setWantedPosition(animal.getX(), animal.getY(), animal.getZ(), 0);
		animal.setDeltaMovement(animal.getDeltaMovement().multiply(0.2, 1, 0.2));
	}

	private boolean isDropAhead() {
		BlockPos edge = BlockPos.containing(animal.position().add(heading.scale(animal.getBbWidth() / 2 + 1)));
		for (int down = 0; down <= DEEPEST_STEP; down++) {
			BlockPos pos = edge.below(down);
			if (!animal.level().getBlockState(pos).getCollisionShape(animal.level(), pos).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void stop() {
		Gestures.set(animal, Gestures.THREAT, false);
		animal.getNavigation().stop();
	}
}
