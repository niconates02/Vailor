package com.vailor.encore.infrastructure.animal;

import com.vailor.core.game.LandRights;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LevelReader;

/** A mother with eggs looks for fitting ground, lays them there and remembers the nest. */
public final class LayEggsGoal<T extends Animal & Brood.Parent> extends MoveToBlockGoal {
	private static final int TAKES = 60;
	/** Whoever guards one place mostly guards what is around it. So each time she looks further off, and soon beyond their land. */
	private static final int KEEPS_OFF = 8;
	private final T mother;
	private final LandRights rights = new LandRights();
	private int laying;

	public LayEggsGoal(T mother) {
		super(mother, 1, 16, 3);
		this.mother = mother;
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(40 + mob.getRandom().nextInt(60));
	}

	@Override
	public boolean canUse() {
		return mother.brood().isCarried() && !mother.isBaby() && mother.getTarget() == null && super.canUse() && mayLayAt(blockPos.above());
	}

	private boolean mayLayAt(BlockPos nest) {
		return mother.level() instanceof ServerLevel level && rights.allow(level, nest, mother);
	}

	@Override
	public boolean canContinueToUse() {
		return mother.brood().isCarried() && mother.getTarget() == null && super.canContinueToUse();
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
		if (isReachedTarget() && ++laying >= TAKES && isValidTarget(mob.level(), blockPos) && mayLayAt(blockPos.above())) {
			BlockPos nest = blockPos.above().immutable();
			mother.brood().eggs().layAt(mother.level(), nest, mother.getRandom());
			mother.brood().laidAt(nest);
		}
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return level.isEmptyBlock(pos.above()) && mother.brood().eggs().canRestOn(level, pos)
				&& !rights.wasRefused(mother.level(), pos.above(), KEEPS_OFF);
	}
}
