package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Moves an animal that is holding someone: into the water, then down and round. */
final class DragAndRollGoal extends Goal {
	private static final int SEARCH = 10;
	private static final int SEARCH_EVERY = 10;
	private final WildAnimal animal;
	private int untilSearch;

	DragAndRollGoal(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** The nearest water deep enough to pull someone under, or failing that any water. */
	static Optional<BlockPos> waterNear(WildAnimal animal, int range) {
		BlockPos shallow = null;
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(animal.blockPosition(), range, 3, range)) {
			if (isWater(animal, pos)) {
				if (isWater(animal, pos.below())) {
					return Optional.of(pos.immutable());
				}
				shallow = shallow == null ? pos.immutable() : shallow;
			}
		}
		return Optional.ofNullable(shallow);
	}

	private static boolean isWater(WildAnimal animal, BlockPos pos) {
		return animal.level().getFluidState(pos).is(FluidTags.WATER);
	}

	@Override
	public boolean canUse() {
		return animal.isHolding();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		untilSearch = 0;
	}

	@Override
	public void tick() {
		if (animal.isRolling()) {
			animal.getNavigation().stop();
			// Down to where there is room, then turn on the spot.
			Vec3 drift = animal.getDeltaMovement().scale(0.6);
			double sink = !animal.isInWater() ? animal.getDeltaMovement().y
					: isWater(animal, animal.blockPosition().below()) ? -0.04 : 0;
			animal.setDeltaMovement(drift.x, sink, drift.z);
		} else if (--untilSearch <= 0) {
			untilSearch = SEARCH_EVERY;
			waterNear(animal, SEARCH).ifPresent(pos ->
					animal.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.3));
		}
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
