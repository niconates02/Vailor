package com.vailor.wilds.infrastructure.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;

/** An amphibious animal with nothing to do on land goes back in. */
public class ReturnToWaterGoal extends FindPlaceGoal {
	public ReturnToWaterGoal(WildAnimal animal, double speed) {
		super(animal, speed, 16, 3, -1);
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(40 + mob.getRandom().nextInt(60));
	}

	@Override
	public boolean canUse() {
		return !mob.isInWater() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return !mob.isInWater() && tryTicks <= 600 && isValidTarget(mob.level(), blockPos);
	}

	@Override
	protected BlockPos getMoveToTarget() {
		return blockPos;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
