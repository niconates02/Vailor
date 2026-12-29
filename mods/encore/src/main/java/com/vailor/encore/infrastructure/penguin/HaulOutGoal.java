package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.infrastructure.animal.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;

/** Gets out of the water when a hunter swims near, and stays on dry ground until it is gone. */
final class HaulOutGoal extends MoveToBlockGoal {
	private static final int STAYS_AFTER = 100;
	private static final double SEES = 16;
	private final Penguin penguin;
	private int safeFor;

	HaulOutGoal(Penguin penguin) {
		super(penguin, 2, 20, 6);
		this.penguin = penguin;
	}

	private boolean isInDanger() {
		return !penguin.level().getEntitiesOfClass(LivingEntity.class, penguin.getBoundingBox().inflate(SEES),
				e -> e.isAlive() && !e.isBaby() && e.isInWater() && e.is(Penguin.FEARED)).isEmpty();
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(10);
	}

	@Override
	public boolean canUse() {
		if (nextStartTick > 0) {
			nextStartTick--;
			return false;
		}
		nextStartTick = nextStartTick(mob);
		return isInDanger() && findNearestBlock();
	}

	@Override
	public void start() {
		super.start();
		penguin.setTarget(null);
		safeFor = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return safeFor < STAYS_AFTER && isValidTarget(mob.level(), blockPos);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (tickOfSafety()) {
			mob.getNavigation().stop();
			return;
		}
		super.tick();
	}

	/** Counts how long it has been out of reach with nothing in sight. */
	private boolean tickOfSafety() {
		boolean ashore = !mob.isInWater() && mob.onGround() && isReachedTarget();
		if (mob.tickCount % 10 == 0) {
			safeFor = isInDanger() ? 0 : safeFor + 10;
		}
		return ashore;
	}

	@Override
	public double acceptedDistance() {
		return 1.2 + mob.getBbWidth() / 2;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return Places.isDryGround(level, pos);
	}
}
