package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.infrastructure.animal.FindPlaceGoal;
import com.vailor.encore.infrastructure.animal.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;

/** Hungry, it goes to the water. Fishing trips, not a life at sea. */
final class GoFishingGoal extends FindPlaceGoal {
	private static final int TRIES = 600;
	private final Penguin penguin;

	GoFishingGoal(Penguin penguin) {
		super(penguin, 1, 16, 3, -1);
		this.penguin = penguin;
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(40 + mob.getRandom().nextInt(60));
	}

	@Override
	public boolean canUse() {
		return penguin.wantsFish() && !penguin.isInWater() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return !penguin.isInWater() && tryTicks <= TRIES && isValidTarget(penguin.level(), blockPos);
	}

	@Override
	protected BlockPos getMoveToTarget() {
		return blockPos;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return Places.isWater(level, pos);
	}
}
