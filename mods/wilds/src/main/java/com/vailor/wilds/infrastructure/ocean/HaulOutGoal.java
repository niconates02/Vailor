package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;

/** Gets out of the water when a hunter swims near, and stays on dry ground until it is gone. */
final class HaulOutGoal extends MoveToBlockGoal {
	private static final int STAYS_AFTER = 100;
	private final WildAnimal animal;
	private final Predicate<LivingEntity> feared;
	private final double range;
	private int safeFor;

	HaulOutGoal(WildAnimal animal, double speed, double range, Predicate<LivingEntity> feared) {
		super(animal, speed, 20, 6);
		this.animal = animal;
		this.range = range;
		this.feared = feared;
	}

	private boolean isInDanger() {
		return !animal.level().getEntitiesOfClass(LivingEntity.class, animal.getBoundingBox().inflate(range),
				e -> e != animal && e.isAlive() && e.isInWater() && feared.test(e)).isEmpty();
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
		animal.setTarget(null);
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
		return Waters.isDryGround(level, pos);
	}
}
