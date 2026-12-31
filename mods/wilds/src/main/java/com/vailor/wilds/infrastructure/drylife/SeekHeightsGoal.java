package com.vailor.wilds.infrastructure.drylife;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Tired, it walks to the foot of higher ground near by. From there it leaps. */
final class SeekHeightsGoal extends Goal {
	private static final int LOOKS_EVERY = 40;
	private static final int LOOKS_AT = 24;
	private static final int FAR = 14;
	private static final int HIGHEST = 8;
	private static final double SPEED = 0.8;
	private final Bighorn animal;
	private @Nullable BlockPos height;

	SeekHeightsGoal(Bighorn animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (!animal.isLookingForBed() || animal.isLeashed() || animal.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		height = find(animal.getRandom());
		return height != null;
	}

	private @Nullable BlockPos find(RandomSource random) {
		BlockPos here = animal.blockPosition();
		BlockPos nearest = null;
		for (int i = 0; i < LOOKS_AT; i++) {
			BlockPos there = here.offset(random.nextInt(2 * FAR + 1) - FAR, 0, random.nextInt(2 * FAR + 1) - FAR);
			if (!animal.level().hasChunkAt(there)) {
				continue;
			}
			BlockPos top = animal.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, there);
			int rise = top.getY() - here.getY();
			if (rise >= 2 && rise <= HIGHEST && Bighorn.isGoodGround(animal.level(), top.below())
					&& (nearest == null || top.distSqr(here) < nearest.distSqr(here))) {
				nearest = top;
			}
		}
		return nearest;
	}

	@Override
	public void start() {
		if (height != null) {
			animal.getNavigation().moveTo(height.getX() + 0.5, animal.getY(), height.getZ() + 0.5, SPEED);
		}
	}

	@Override
	public boolean canContinueToUse() {
		return animal.isLookingForBed() && !animal.getNavigation().isDone();
	}

	@Override
	public void stop() {
		height = null;
		animal.getNavigation().stop();
	}
}
