package com.vailor.encore.infrastructure.penguin;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** When hungry, goes after the nearest fish, for a while. It leaves the last two of a kind alone, and any that is somebody's. */
final class CatchFishGoal extends Goal {
	private static final int LOOK_EVERY = 40;
	private static final int LONGEST = 300;
	private static final double FARTHEST = 24;
	private static final int LONGEST_ASHORE = 60;
	private static final int LEAVES = 2;
	private final Penguin penguin;
	private @Nullable LivingEntity fish;
	private Vec3 start = Vec3.ZERO;
	private int ticks;
	private int ashore;

	CatchFishGoal(Penguin penguin) {
		this.penguin = penguin;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	private static boolean isKept(LivingEntity fish) {
		return fish.hasCustomName() || fish.isPassenger() || fish instanceof Bucketable pet && pet.fromBucket();
	}

	@Override
	public boolean canUse() {
		if (penguin.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0 || penguin.isBaby() || !penguin.wantsFish()) {
			return false;
		}
		double range = penguin.getAttributeValue(Attributes.FOLLOW_RANGE);
		List<LivingEntity> around = penguin.level().getEntitiesOfClass(LivingEntity.class, penguin.getBoundingBox().inflate(range, range / 2, range),
				other -> other.isAlive() && other.is(Penguin.PREY));
		fish = around.stream()
				.filter(prey -> !isKept(prey) && !prey.isBaby() && penguin.canAttack(prey)
						&& around.stream().filter(other -> other != prey && other.getType() == prey.getType()).count() >= LEAVES)
				.sorted(Comparator.comparingDouble(penguin::distanceToSqr)).limit(4)
				.filter(prey -> penguin.getSensing().hasLineOfSight(prey)).findFirst().orElse(null);
		return fish != null;
	}

	@Override
	public void start() {
		penguin.setTarget(fish);
		start = penguin.position();
		ticks = 0;
		ashore = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return fish != null && fish.isAlive() && penguin.getTarget() == fish && !isKept(fish)
				&& ticks < adjustedTickDelay(LONGEST) && ashore < adjustedTickDelay(LONGEST_ASHORE) && penguin.position().closerThan(start, FARTHEST);
	}

	@Override
	public void tick() {
		ticks++;
		ashore = penguin.isInWater() ? 0 : ashore + 1;
	}

	@Override
	public void stop() {
		if (penguin.getTarget() == fish) {
			penguin.setTarget(null);
		}
		if (fish != null && fish.isAlive()) {
			penguin.missedItsFish();
		}
		fish = null;
	}
}
