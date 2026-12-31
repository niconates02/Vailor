package com.vailor.wilds.infrastructure.coast;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** With nothing left to do in the air or on the water, goes back to stand on the beach. */
final class ComeAshoreGoal extends Goal {
	private static final int LOOKS_EVERY = 8;
	private static final int LONGEST = 300;
	private static final int RANGE = 22;
	private final CoastBird bird;
	private final Landing landing;
	private @Nullable BlockPos ground;
	private int left;

	ComeAshoreGoal(CoastBird bird) {
		this.bird = bird;
		this.landing = new Landing(bird);
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (bird.isPassenger() || bird.isLeashed() || !Shore.isAloft(bird) && !bird.isInWater()
				|| bird.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		ground = Shore.landing(bird, RANGE);
		return ground != null;
	}

	@Override
	public void start() {
		left = LONGEST;
	}

	@Override
	public boolean canContinueToUse() {
		return ground != null && left > 0 && !bird.isLeashed();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (ground != null && landing.flyTo(ground)) {
			ground = null;
		}
	}
}
