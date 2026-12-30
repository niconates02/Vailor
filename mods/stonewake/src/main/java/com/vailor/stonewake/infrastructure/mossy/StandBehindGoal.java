package com.vailor.stonewake.infrastructure.mossy;

import com.vailor.stonewake.domain.Order;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where there is fighting it stands behind, and comes no nearer until it is over. */
final class StandBehindGoal extends Goal {
	/** A step more than the six blocks it means to keep. */
	private static final double STEPS_BACK_WITHIN = 7;
	private static final double WAITS_WITHIN = 9;
	private static final double OWNER_WALKS_ON = 16;
	/** Often, for in full stride it is a block further in every five ticks. */
	private static final int LOOKS_EVERY = 2;

	private final MossyGolem golem;
	private @Nullable LivingEntity enemy;
	private int nextLook;

	StandBehindGoal(MossyGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (golem.tickCount < nextLook) {
			return false;
		}
		nextLook = golem.tickCount + LOOKS_EVERY;
		enemy = mayMove() ? Patients.nearestEnemy(golem, STEPS_BACK_WITHIN) : null;
		return enemy != null;
	}

	@Override
	public boolean canContinueToUse() {
		if (golem.tickCount >= nextLook) {
			nextLook = golem.tickCount + LOOKS_EVERY;
			enemy = Patients.nearestEnemy(golem, WAITS_WITHIN);
		}
		return enemy != null && mayMove();
	}

	/** An owner who runs away is followed all the same. */
	private boolean mayMove() {
		LivingEntity owner = golem.order() == Order.FOLLOW ? golem.ownerHere() : null;
		return golem.isFree() && !golem.isResting() && (owner == null || golem.closerThan(owner, OWNER_WALKS_ON));
	}

	@Override
	public void start() {
		golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (enemy == null) {
			return;
		}
		golem.getLookControl().setLookAt(enemy);
		if (golem.getNavigation().isDone() && golem.closerThan(enemy, STEPS_BACK_WITHIN)) {
			Vec3 away = DefaultRandomPos.getPosAway(golem, 10, 4, enemy.position());
			if (away != null && away.distanceTo(enemy.position()) > golem.distanceTo(enemy)) {
				golem.getNavigation().moveTo(away.x, away.y, away.z, 1.7);
			}
		}
	}

	@Override
	public void stop() {
		enemy = null;
		golem.getNavigation().stop();
	}
}
