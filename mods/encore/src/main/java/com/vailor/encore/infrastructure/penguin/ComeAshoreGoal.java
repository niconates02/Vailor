package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.infrastructure.animal.FindPlaceGoal;
import com.vailor.encore.infrastructure.animal.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;

/** Fed, or tired of the water, it goes back to land. */
final class ComeAshoreGoal extends FindPlaceGoal {
	private static final int CLOSE_TO_WATER = 4;
	private final Penguin penguin;

	ComeAshoreGoal(Penguin penguin) {
		super(penguin, 1.2, 20, 6, 0);
		this.penguin = penguin;
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(80 + mob.getRandom().nextInt(80));
	}

	@Override
	public boolean canUse() {
		return penguin.isInWater() && penguin.getTarget() == null && !penguin.wantsFish() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return !isReachedTarget() && penguin.getTarget() == null && super.canContinueToUse();
	}

	@Override
	public double acceptedDistance() {
		return 1.2;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return Places.isShore(level, pos, CLOSE_TO_WATER);
	}
}
