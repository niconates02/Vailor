package com.vailor.wilds.infrastructure.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;

/** A mother with eggs looks for fitting ground, lays them there and remembers the nest. */
final class LayEggsGoal extends MoveToBlockGoal {
	private static final int TAKES = 60;
	private final WildAnimal animal;
	private final Refusals refusals = new Refusals();
	private int laying;

	LayEggsGoal(WildAnimal animal) {
		super(animal, 1, 16, 3);
		this.animal = animal;
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(40 + mob.getRandom().nextInt(60));
	}

	@Override
	public boolean canUse() {
		return animal.carriesEggs() && !animal.isBaby() && animal.getTarget() == null && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return animal.carriesEggs() && animal.getTarget() == null && super.canContinueToUse();
	}

	@Override
	public double acceptedDistance() {
		return 1.2 + mob.getBbWidth() / 2;
	}

	@Override
	public void start() {
		super.start();
		laying = 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (isReachedTarget() && ++laying >= TAKES) {
			AnimalEggBlock eggs = animal.eggs();
			BlockPos nest = blockPos.above();
			if (eggs != null && isValidTarget(mob.level(), blockPos) && refusals.isOpenTo(animal, nest)) {
				eggs.layAt(animal.level(), nest, animal.getRandom());
				animal.setNest(nest.immutable());
				animal.setCarriesEggs(false);
			}
		}
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		AnimalEggBlock eggs = animal.eggs();
		return eggs != null && level.isEmptyBlock(pos.above()) && eggs.canRestOn(level, pos) && !refusals.knows(animal, pos.above());
	}
}
