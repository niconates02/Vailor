package com.vailor.stonewake.infrastructure.obsidian;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.Footwork;
import com.vailor.stonewake.domain.Footwork.Spot;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import org.jspecify.annotations.Nullable;

/** Steps in front of a creeper whose fuse burns, and knocks it away. What gets through hits obsidian. */
final class CoverGoal extends Goal {
	private static final double SEES = 16;
	/** A creeper farther than this from everybody harms nobody. */
	private static final double HARMS_WITHIN = 7;
	private static final double HURRIES = 1.8;

	private final ObsidianGolem golem;
	private @Nullable Creeper creeper;
	private @Nullable LivingEntity ward;

	CoverGoal(ObsidianGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (golem.order() == Order.REST || !golem.isFree()) {
			return false;
		}
		creeper = golem.level().getEntitiesOfClass(Creeper.class, golem.getBoundingBox().inflate(SEES, 6, SEES), this::isDanger).stream()
				.min(Comparator.comparingDouble(golem::distanceToSqr)).orElse(null);
		ward = creeper == null ? null : golem.wardNear(creeper);
		return ward != null;
	}

	private boolean isDanger(Creeper one) {
		if (!one.isAlive() || one.getSwellDir() <= 0 && !one.isIgnited()) {
			return false;
		}
		LivingEntity near = golem.wardNear(one);
		return near != null && near.distanceTo(one) < HARMS_WITHIN;
	}

	@Override
	public boolean canContinueToUse() {
		return creeper != null && ward != null && ward.isAlive() && ward.level() == golem.level() && golem.order() != Order.REST && golem.isFree() && isDanger(creeper);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		golem.setCovering(true);
	}

	@Override
	public void stop() {
		golem.setCovering(false);
		golem.getNavigation().stop();
		creeper = null;
		ward = null;
	}

	@Override
	public void tick() {
		if (creeper == null || ward == null) {
			return;
		}
		golem.getLookControl().setLookAt(creeper, 30, 30);
		Spot spot = Footwork.between(ObsidianGolem.spot(ward), ObsidianGolem.spot(creeper));
		if (!golem.getNavigation().moveTo(spot.x(), ward.getY(), spot.z(), HURRIES)) {
			golem.getMoveControl().setWantedPosition(spot.x(), ward.getY(), spot.z(), HURRIES);
		}
		if (golem.canStrike() && golem.canAttack(creeper) && golem.isWithinMeleeAttackRange(creeper) && golem.getSensing().hasLineOfSight(creeper)) {
			golem.doHurtTarget((ServerLevel) golem.level(), creeper);
		}
	}
}
