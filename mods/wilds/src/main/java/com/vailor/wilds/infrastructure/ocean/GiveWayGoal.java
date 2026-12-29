package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Drops everything and swims off when something it fears comes near. */
final class GiveWayGoal extends Goal {
	private static final int LOOK_EVERY = 10;
	private static final int STROKE = 10;
	private final WildAnimal animal;
	private final Predicate<LivingEntity> feared;
	private final double range;
	private final double speed;
	private @Nullable LivingEntity danger;

	GiveWayGoal(WildAnimal animal, double range, double speed, Predicate<LivingEntity> feared) {
		this.animal = animal;
		this.range = range;
		this.speed = speed;
		this.feared = feared;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (animal.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0 || !animal.isInWater() || animal.isHolding()) {
			return false;
		}
		danger = null;
		double nearest = range * range;
		for (LivingEntity other : animal.level().getEntitiesOfClass(LivingEntity.class, animal.getBoundingBox().inflate(range),
				e -> e != animal && e.isAlive() && e.isInWater() && feared.test(e))) {
			if (animal.distanceToSqr(other) < nearest) {
				nearest = animal.distanceToSqr(other);
				danger = other;
			}
		}
		return danger != null;
	}

	@Override
	public boolean canContinueToUse() {
		return danger != null && danger.isAlive() && animal.isInWater() && animal.distanceTo(danger) < range * 1.5;
	}

	@Override
	public void start() {
		if (animal.getTarget() != null) {
			animal.giveUp();
		}
		swimOff();
	}

	@Override
	public void tick() {
		if (animal.getNavigation().isDone()) {
			swimOff();
		}
	}

	/** Straight away if there is water there, otherwise as nearly so as it can. */
	private void swimOff() {
		Vec3 away = animal.position().subtract(danger.position()).multiply(1, 0, 1);
		away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, animal.getYRot()) : away.normalize();
		for (int turn : new int[] {0, 40, -40, 80, -80}) {
			Vec3 to = animal.position().add(away.yRot((float) Math.toRadians(turn)).scale(STROKE));
			if (Waters.isWater(animal.level(), BlockPos.containing(to))
					&& animal.getNavigation().moveTo(to.x, to.y, to.z, speed)) {
				return;
			}
		}
	}

	@Override
	public void stop() {
		danger = null;
		animal.getNavigation().stop();
	}
}
