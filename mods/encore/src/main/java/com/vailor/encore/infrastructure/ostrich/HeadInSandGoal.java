package com.vailor.encore.infrastructure.ostrich;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What it cannot see is not there. It buries its head for the fun of it on sand, and in any soft
 * ground when something frightens it and it finds no way out. Belongs right below the goal that runs.
 */
final class HeadInSandGoal extends Goal {
	private static final int FOR_FUN_EVERY = 1200;
	private static final int LASTS = 70;
	/** Looks for a way out this many times first; there are ten to a second. */
	private static final int TRIES_TO_RUN = 12;
	private static final int THEN_LOOKS_ROUND_FOR = 200;
	private final Ostrich ostrich;
	private int cornered;
	private int left;
	private int againAt;
	private boolean afraid;

	HeadInSandGoal(Ostrich ostrich) {
		this.ostrich = ostrich;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private BlockState ground() {
		return ostrich.level().getBlockState(ostrich.getOnPos());
	}

	private boolean canStandStill() {
		return ostrich.onGround() && !ostrich.isVehicle() && !ostrich.isLeashed() && !ostrich.isInWater() && !ostrich.isBaby()
				&& !ostrich.isOrderedToSit() && !ostrich.isInLove();
	}

	@Override
	public boolean canUse() {
		if (!canStandStill() || ostrich.tickCount < againAt) {
			cornered = 0;
			return false;
		}
		// The game asks this only while the goal that runs has not found anywhere to run to.
		if (ostrich.isFrightened()) {
			afraid = ++cornered > TRIES_TO_RUN && (ground().is(BlockTags.SAND) || ground().is(BlockTags.SUBSTRATE_OVERWORLD));
			return afraid;
		}
		cornered = 0;
		afraid = false;
		return ostrich.getRandom().nextInt(reducedTickDelay(FOR_FUN_EVERY)) == 0 && ground().is(BlockTags.SAND);
	}

	/** On sand for fun it still notices what comes. When cornered it would rather not. */
	@Override
	public boolean canContinueToUse() {
		return left > 0 && canStandStill() && ostrich.hurtTime == 0 && (afraid || !ostrich.isFrightened() && ground().is(BlockTags.SAND));
	}

	@Override
	public void start() {
		cornered = 0;
		left = adjustedTickDelay(LASTS);
		ostrich.getNavigation().stop();
		ostrich.hold(Ostrich.HEAD_DOWN, true);
	}

	@Override
	public void tick() {
		left--;
		ostrich.getNavigation().stop();
		if (left == adjustedTickDelay(LASTS - 10) || left == adjustedTickDelay(8)) {
			kickUpDust();
		}
	}

	private void kickUpDust() {
		double turn = Math.toRadians(ostrich.yBodyRot);
		double x = ostrich.getX() - Math.sin(turn) * 0.8;
		double z = ostrich.getZ() + Math.cos(turn) * 0.8;
		BlockState ground = ground();
		if (!ground.isAir()) {
			((ServerLevel) ostrich.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, ostrich.getY() + 0.1, z,
					14, 0.15, 0.05, 0.15, 0.05);
			SoundEvents.SAND.breakSound().ifPresent(sound -> ostrich.playSound(sound, 0.6F, 1.2F));
		}
	}

	@Override
	public void stop() {
		ostrich.hold(Ostrich.HEAD_DOWN, false);
		againAt = ostrich.tickCount + THEN_LOOKS_ROUND_FOR;
	}
}
