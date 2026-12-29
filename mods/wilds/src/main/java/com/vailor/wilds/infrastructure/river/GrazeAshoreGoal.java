package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** After dark it climbs out and mows the banks, the tallest grass first. */
final class GrazeAshoreGoal extends MoveToBlockGoal {
	private static final TagKey<Block> MOWS = AnimalType.blockTag("hippos_mow");
	private static final int CHEWS_FOR = 100;
	private final Hippo hippo;
	private int chewing;
	private boolean picky;

	GrazeAshoreGoal(Hippo hippo) {
		super(hippo, 0.9, 14, 3);
		this.hippo = hippo;
	}

	private boolean isGrazingTime() {
		return hippo.isActiveNow() && hippo.getTarget() == null && !hippo.isInLove();
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(60 + mob.getRandom().nextInt(100));
	}

	@Override
	public boolean canUse() {
		// Mostly it looks for something tall. Now and then the turf will do.
		picky = hippo.getRandom().nextInt(4) != 0;
		return isGrazingTime() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return isGrazingTime() && chewing > 0 && tryTicks <= 400 && isTurf(mob.level(), blockPos);
	}

	@Override
	public void start() {
		super.start();
		chewing = adjustedTickDelay(CHEWS_FOR);
	}

	@Override
	public double acceptedDistance() {
		// It has to climb out first.
		return hippo.isInWater() ? 0.5 : 1.6 + hippo.getBbWidth() / 2;
	}

	@Override
	public void tick() {
		super.tick();
		boolean there = isReachedTarget() && !hippo.isInWater();
		Gestures.set(hippo, Gestures.LOW, there);
		if (there) {
			hippo.getNavigation().stop();
			hippo.getLookControl().setLookAt(blockPos.getX() + 0.5, blockPos.getY() + 1, blockPos.getZ() + 0.5);
			ServerLevel level = (ServerLevel) hippo.level();
			if (--chewing == 0 && Ground.mayChange(hippo, blockPos.above())) {
				hippo.mow(level, blockPos.above());
			}
		}
	}

	@Override
	public void stop() {
		super.stop();
		Gestures.set(hippo, Gestures.LOW, false);
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return isTurf(level, pos) && (!picky || level.getBlockState(pos.above()).is(MOWS));
	}

	private static boolean isTurf(LevelReader level, BlockPos pos) {
		return level.getBlockState(pos).is(Blocks.GRASS_BLOCK) && level.getFluidState(pos.above()).isEmpty()
				&& !level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.UP)
				&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
	}
}
