package com.vailor.encore.infrastructure.meerkat;

import com.vailor.encore.infrastructure.meerkat.Meerkat.Pose;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** After a call: run to the burrow and stay down until it has been quiet for a while. */
final class TakeCoverGoal extends Goal {
	private static final double SLIPS_IN = 0.6;
	private static final double RUNS_AT = 1.6;

	private final Meerkat meerkat;
	private @Nullable BlockPos burrow;
	private int ticks;

	TakeCoverGoal(Meerkat meerkat) {
		this.meerkat = meerkat;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!meerkat.isTakingCover() || meerkat.isLeashed() || meerkat.isPassenger()) {
			return false;
		}
		burrow = meerkat.burrow();
		return burrow != null;
	}

	@Override
	public boolean canContinueToUse() {
		return meerkat.isTakingCover() && !meerkat.isLeashed() && burrow != null && meerkat.isBurrow(burrow);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void stop() {
		meerkat.take(Pose.FORAGES);
		meerkat.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (burrow == null) {
			return;
		}
		Vec3 hole = Vec3.atBottomCenterOf(burrow);
		if (meerkat.position().distanceTo(hole) < SLIPS_IN) {
			meerkat.getNavigation().stop();
			meerkat.setDeltaMovement(0, meerkat.getDeltaMovement().y, 0);
			meerkat.take(Pose.UNDERGROUND);
			return;
		}
		if (meerkat.position().distanceTo(hole) < 1.6) {
			// Paths end a little short of the middle.
			meerkat.getMoveControl().setWantedPosition(hole.x, hole.y, hole.z, RUNS_AT);
		} else if (ticks % 10 == 0) {
			meerkat.getNavigation().moveTo(meerkat.getNavigation().createPath(burrow, 0), RUNS_AT);
		}
		ticks++;
	}
}
