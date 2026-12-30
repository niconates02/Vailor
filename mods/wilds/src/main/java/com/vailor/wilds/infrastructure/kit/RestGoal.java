package com.vailor.wilds.infrastructure.kit;

import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;

/** Outside its active hours, goes to the nearest fitting block and settles down on it. */
public final class RestGoal extends FindPlaceGoal {
	private final BiPredicate<LevelReader, BlockPos> place;

	/** @param place whether the animal could rest on top of this block */
	public RestGoal(WildAnimal animal, double speed, int range, BiPredicate<LevelReader, BlockPos> place) {
		super(animal, speed, range, 3, 0);
		this.place = place;
	}

	private boolean isTired() {
		return !animal.isActiveNow() && animal.getTarget() == null && !animal.isInLove() && !animal.isTame()
				&& !animal.carriesEggs();
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(60 + mob.getRandom().nextInt(60));
	}

	@Override
	public boolean canUse() {
		return isTired() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return isTired() && (isReachedTarget() || tryTicks <= 600) && isValidTarget(mob.level(), blockPos);
	}

	@Override
	public double acceptedDistance() {
		// A big one could be near enough and still have its tail end in the water.
		return mob.isInWater() ? 1 : 1.2 + mob.getBbWidth() * (mob.getBbWidth() > 2 ? 0.75 : 0.5);
	}

	@Override
	public void tick() {
		super.tick();
		boolean settled = isReachedTarget() && mob.onGround() && !mob.isInWater();
		if (settled) {
			mob.getNavigation().stop();
		}
		animal.setResting(settled);
	}

	@Override
	public void stop() {
		super.stop();
		animal.setResting(false);
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return place.test(level, pos);
	}
}
