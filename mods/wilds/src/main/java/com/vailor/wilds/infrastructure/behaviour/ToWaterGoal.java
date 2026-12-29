package com.vailor.wilds.infrastructure.behaviour;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Now and then heads for open water nearby, and once in it, for another spot of water. */
public final class ToWaterGoal extends Goal {
	private static final int TRIES = 16;
	private final WildAnimal animal;
	private final double speed;
	private final int range;
	private final int every;
	private final int deepest;

	/**
	 * @param every   ticks between two trips, on average
	 * @param deepest how deep the water may be, in blocks
	 */
	public ToWaterGoal(WildAnimal animal, double speed, int range, int every, int deepest) {
		this.animal = animal;
		this.speed = speed;
		this.range = range;
		this.every = every;
		this.deepest = deepest;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (animal.isVehicle() || animal.isTame() || animal.getTarget() != null || animal.isResting()
				|| animal.getRandom().nextInt(reducedTickDelay(every)) != 0) {
			return false;
		}
		BlockPos water = find();
		return water != null && animal.getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, speed);
	}

	private @Nullable BlockPos find() {
		for (int i = 0; i < TRIES; i++) {
			BlockPos.MutableBlockPos pos = animal.blockPosition().offset(animal.getRandom().nextIntBetweenInclusive(-range, range), 2,
					animal.getRandom().nextIntBetweenInclusive(-range, range)).mutable();
			if (!animal.level().hasChunkAt(pos)) {
				continue;
			}
			for (int down = 0; down < 6 && animal.level().isEmptyBlock(pos); down++) {
				pos.move(0, -1, 0);
			}
			if (isWater(pos) && !isWater(pos.above()) && animal.isWithinHome(pos) && !isWater(pos.below(deepest))) {
				return pos.immutable();
			}
		}
		return null;
	}

	private boolean isWater(BlockPos pos) {
		return animal.level().getFluidState(pos).is(FluidTags.WATER);
	}

	@Override
	public boolean canContinueToUse() {
		return !animal.getNavigation().isDone() && !animal.isVehicle();
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
