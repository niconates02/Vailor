package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A bird of the forest floor that spends the night on top of a tree. In the morning it comes down again. */
final class TreetopGoal extends Goal {
	private static final int EVERY = 40;
	private static final int TRIES = 40;
	private static final int RANGE = 12;
	private static final int LOWEST = 2;
	private static final int HIGHEST = 16;
	private static final int PATIENCE = 400;
	private final WildAnimal bird;
	/** Where it stands once it is there. */
	private @Nullable BlockPos place;
	/** Null while it walks to where it can take off. */
	private @Nullable Flutter flight;
	private int ticks;

	TreetopGoal(WildAnimal bird) {
		this.bird = bird;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	private boolean isTired() {
		return !bird.isActiveNow() && !bird.isInLove();
	}

	private boolean isTree(BlockPos ground) {
		BlockState state = bird.level().getBlockState(ground);
		return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
	}

	private boolean isUnderTheSky(BlockPos pos) {
		return bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
	}

	@Override
	public boolean canUse() {
		if (bird.isBaby() || bird.isLeashed() || bird.isPassenger() || !bird.onGround()
				|| bird.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		boolean aloft = isTree(bird.getOnPos());
		if (isTired() == aloft) {
			place = aloft ? bird.blockPosition() : null;
			return aloft;
		}
		place = find(!aloft);
		return place != null && (isUnderTheSky(bird.blockPosition()) || walksIntoTheOpen());
	}

	/** The nearest of a few treetops, or some ground without a tree over it. */
	private @Nullable BlockPos find(boolean tree) {
		BlockPos from = bird.blockPosition();
		BlockPos nearest = null;
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = from.offset(bird.getRandom().nextIntBetweenInclusive(-RANGE, RANGE), 0, bird.getRandom().nextIntBetweenInclusive(-RANGE, RANGE));
			if (!bird.level().hasChunkAt(pos)) {
				continue;
			}
			BlockPos top = bird.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
			int up = top.getY() - from.getY();
			boolean fits = tree ? isTree(top.below()) && up >= LOWEST && up <= HIGHEST
					: !isTree(top.below()) && up < 0 && bird.level().getBlockState(top.below()).isFaceSturdy(bird.level(), top.below(), Direction.UP);
			if (fits && bird.isWithinHome(top) && (nearest == null || top.distSqr(from) < nearest.distSqr(from))) {
				nearest = top;
			}
		}
		return nearest;
	}

	private boolean walksIntoTheOpen() {
		BlockPos from = bird.blockPosition();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = from.offset(bird.getRandom().nextIntBetweenInclusive(-RANGE, RANGE), 0, bird.getRandom().nextIntBetweenInclusive(-RANGE, RANGE));
			if (bird.level().hasChunkAt(pos)) {
				BlockPos top = bird.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
				if (Math.abs(top.getY() - from.getY()) <= 3 && !isTree(top.below())) {
					return bird.getNavigation().moveTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 1.1);
				}
			}
		}
		return false;
	}

	@Override
	public void start() {
		ticks = 0;
		flight = null;
	}

	@Override
	public boolean canContinueToUse() {
		return place != null && (bird.isResting() ? isTired() && isTree(place.below()) : ticks < PATIENCE);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (place == null || bird.isResting()) {
			return;
		}
		if (flight == null) {
			if (!isUnderTheSky(bird.blockPosition())) {
				if (bird.getNavigation().isDone()) {
					place = null;
				}
				return;
			}
			bird.getNavigation().stop();
			flight = new Flutter(bird, Vec3.atBottomCenterOf(place));
			if (!bird.blockPosition().closerThan(place, 1.5)) {
				bird.playSound(SoundEvents.PARROT_FLY, 1, 0.7F);
			}
		}
		if (flight.fly()) {
			if (isTired()) {
				bird.setResting(true);
			} else {
				place = null;
			}
		}
	}

	@Override
	public void stop() {
		bird.setResting(false);
		place = null;
		flight = null;
	}
}
