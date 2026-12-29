package com.vailor.encore.infrastructure.meerkat;

import com.vailor.encore.infrastructure.meerkat.Meerkat.Pose;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Climbs the highest spot nearby, stands up and looks around. The looking itself is {@link Meerkat}'s. */
final class StandWatchGoal extends Goal {
	private static final int CHANCE = 40;
	private static final int REACH = 4;
	private static final int TICKS_TO_CLIMB = 100;

	private final Meerkat meerkat;
	private @Nullable BlockPos post;
	private int ticks;
	private float heading;

	StandWatchGoal(Meerkat meerkat) {
		this.meerkat = meerkat;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (meerkat.isBaby() || meerkat.isInWater() || meerkat.isTakingCover()) {
			return false;
		}
		if (meerkat.duty().isOnWatch()) {
			return true;
		}
		return meerkat.duty().mayTakeOver(false) && meerkat.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0
				&& meerkat.duty().mayTakeOver(meerkat.group().stream().anyMatch(other -> other.duty().isOnWatch()));
	}

	@Override
	public boolean canContinueToUse() {
		return meerkat.duty().isOnWatch() && !meerkat.isInWater() && !meerkat.isTakingCover();
	}

	@Override
	public void start() {
		if (!meerkat.duty().isOnWatch()) {
			meerkat.duty().takeOver();
		}
		ticks = 0;
		post = highestNear();
	}

	@Override
	public void stop() {
		meerkat.take(Pose.FORAGES);
		meerkat.getNavigation().stop();
	}

	private @Nullable BlockPos highestNear() {
		BlockPos here = meerkat.blockPosition();
		BlockPos best = null;
		for (int i = 0; i < 16; i++) {
			BlockPos pos = here.offset(meerkat.getRandom().nextIntBetweenInclusive(-REACH, REACH), 3, meerkat.getRandom().nextIntBetweenInclusive(-REACH, REACH));
			while (pos.getY() > (best == null ? here : best).getY()) {
				if (SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(meerkat.level(), pos, meerkat.getType())) {
					best = pos;
					break;
				}
				pos = pos.below();
			}
		}
		return best;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (post != null && ticks < TICKS_TO_CLIMB && !meerkat.blockPosition().equals(post)) {
			if (ticks % 20 == 1 && !meerkat.getNavigation().moveTo(meerkat.getNavigation().createPath(post, 0), 1.1)) {
				post = null;
			}
			return;
		}
		if (meerkat.pose() != Pose.STANDS) {
			meerkat.getNavigation().stop();
			meerkat.take(Pose.STANDS);
			heading = meerkat.getYRot();
		}
		if (ticks % 40 == 0) {
			settleQuarrel();
		}
		if (meerkat.danger() != null) {
			meerkat.getLookControl().setLookAt(meerkat.danger(), 30, 30);
			Vec3 way = meerkat.danger().position().subtract(meerkat.position());
			heading = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
		} else if (ticks % 50 == 0) {
			heading += meerkat.getRandom().nextInt(140) - 70;
		}
		if (meerkat.danger() == null) {
			Vec3 far = meerkat.getEyePosition().add(Vec3.directionFromRotation(0, heading).scale(8));
			meerkat.getLookControl().setLookAt(far.x, far.y, far.z, 8, 10);
		}
	}

	/** Two groups that meet need only one guard. The one with the higher number goes back to foraging. */
	private void settleQuarrel() {
		List<Meerkat> group = meerkat.group();
		if (group.stream().anyMatch(other -> other.duty().isOnWatch() && other.getId() < meerkat.getId())) {
			meerkat.duty().standDown();
		}
	}
}
