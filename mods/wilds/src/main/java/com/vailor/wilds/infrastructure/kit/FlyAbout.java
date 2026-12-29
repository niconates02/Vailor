package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Now and then flies from one perch to another, treetops first. Always aims at somewhere to stand, and
 * returns to a tree it knows before it settles for the ground, so it never strays from its trees.
 */
public final class FlyAbout extends Goal {
	private static final int TRIES = 10;
	private static final int TRIES_FOR_TREES = 7;
	private static final int UP = 7;
	private static final int DOWN = 7;
	private static final int LONGEST = 200;
	private static final int FAR = 24;
	private final WildAnimal bird;
	private final double speed;
	private final int every;
	private final int range;
	private @Nullable BlockPos knownTree;
	private @Nullable BlockPos perch;
	/** It bumped its head on the way. The next flight goes elsewhere, or it would try the same for ever. */
	private boolean missed;
	private int ticks;

	/** @param every ticks between flights, on average */
	public FlyAbout(WildAnimal bird, double speed, int every, int range) {
		this.bird = bird;
		this.speed = speed;
		this.every = every;
		this.range = range;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		// Never from the air: it has to land first, or it would fly on for ever.
		int patience = bird.isInWater() ? 20 : every;
		if (Flight.isAloft(bird) || bird.isOrderedToSit() || bird.isPassenger() || bird.getRandom().nextInt(reducedTickDelay(patience)) != 0) {
			return false;
		}
		perch = findPerch();
		if (perch == null) {
			return false;
		}
		missed = !bird.getNavigation().moveTo(perch.getX() + 0.5, perch.getY(), perch.getZ() + 0.5, speed);
		return !missed;
	}

	private boolean isTree(BlockPos pos) {
		BlockState state = bird.level().getBlockState(pos);
		return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
	}

	private boolean isTreetop(BlockPos pos) {
		return bird.level().hasChunkAt(pos) && isTree(pos) && bird.level().getBlockState(pos.above()).isAir()
				&& bird.isWithinHome(pos);
	}

	/** The last tree it chose, or else the nearest. Searches only while it knows none. */
	private @Nullable BlockPos findTree(BlockPos from) {
		if (knownTree == null || !knownTree.closerThan(from, FAR) || !isTreetop(knownTree)) {
			knownTree = Nearby.closest(from, range, UP, this::isTreetop);
		}
		return knownTree;
	}

	private @Nullable BlockPos findPerch() {
		RandomSource random = bird.getRandom();
		BlockPos from = bird.blockPosition();
		for (int i = 0; i < TRIES; i++) {
			if (i == TRIES_FOR_TREES && !missed) {
				BlockPos tree = findTree(from);
				if (tree != null && !tree.closerThan(from, 3)) {
					return tree.above();
				}
			}
			BlockPos.MutableBlockPos pos = from.offset(random.nextIntBetweenInclusive(-range, range), UP,
					random.nextIntBetweenInclusive(-range, range)).mutable();
			if (!bird.level().hasChunkAt(pos)) {
				continue;
			}
			for (int y = UP; y >= -DOWN; y--, pos.move(Direction.DOWN)) {
				BlockState state = bird.level().getBlockState(pos);
				// The top one may be a ceiling.
				if (y == UP || state.isAir() || !bird.level().getBlockState(pos.above()).isAir()) {
					continue;
				}
				boolean tree = isTree(pos);
				boolean stands = tree || i >= TRIES_FOR_TREES && state.isFaceSturdy(bird.level(), pos, Direction.UP);
				if (stands && bird.isWithinHome(pos)) {
					if (tree) {
						knownTree = pos.immutable();
					}
					return pos.above();
				}
				break;
			}
		}
		return null;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return !bird.getNavigation().isDone() && ++ticks < reducedTickDelay(LONGEST);
	}

	@Override
	public void stop() {
		missed = perch != null && (bird.getY() < perch.getY() - 0.5 || !perch.closerThan(bird.blockPosition(), 3));
		bird.getNavigation().stop();
	}
}
