package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.Nearby;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Spends the night on top of a tree. */
final class RoostInTree extends Goal {
	private static final int EVERY = 60;
	private static final int RANGE = 14;
	private static final int UP = 6;
	private static final int PATIENCE = 300;
	private final SoaringAnimal bird;
	private PerchFlight flight;
	private @Nullable BlockPos branch;
	private int ticks;

	RoostInTree(SoaringAnimal bird) {
		this.bird = bird;
		flight = new PerchFlight(bird);
		setFlags(EnumSet.of(Flag.MOVE));
	}

	private boolean isTired() {
		return !bird.isActiveNow() && bird.getTarget() == null && !bird.isInLove() && !bird.isLeashed();
	}

	private boolean isBranch(BlockPos pos) {
		BlockState state = bird.level().getBlockState(pos);
		return (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) && bird.level().isEmptyBlock(pos.above()) && bird.isWithinHome(pos);
	}

	@Override
	public boolean canUse() {
		if (!isTired() || bird.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		branch = Nearby.closest(bird.blockPosition(), RANGE, UP, this::isBranch);
		return branch != null;
	}

	@Override
	public void start() {
		ticks = 0;
		flight = new PerchFlight(bird);
	}

	@Override
	public boolean canContinueToUse() {
		return isTired() && branch != null && isBranch(branch) && (bird.isResting() || ticks < PATIENCE);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (branch != null) {
			bird.setResting(flight.flyTo(branch));
		}
	}

	@Override
	public void stop() {
		bird.setResting(false);
		bird.getNavigation().stop();
		branch = null;
	}
}
