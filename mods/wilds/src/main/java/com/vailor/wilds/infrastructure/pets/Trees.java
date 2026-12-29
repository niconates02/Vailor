package com.vailor.wilds.infrastructure.pets;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Finds trees to climb and to perch in. */
public final class Trees {
	private static final int HIGHEST = 16;

	/** A way up a trunk: where to start on the ground, and the highest place to hold on. */
	public record Climb(BlockPos foot, BlockPos top) {
	}

	private Trees() {
	}

	private static boolean isLog(BlockGetter level, BlockPos pos) {
		return level.getBlockState(pos).is(BlockTags.LOGS);
	}

	private static boolean isOpen(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
	}

	/** Beside a trunk, or among leaves. */
	public static boolean isBesideTree(BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState state = level.getBlockState(pos.relative(side));
			if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
				return true;
			}
		}
		return false;
	}

	/** Grown, not built: some of its leaves would wither without it. */
	public static boolean isWild(BlockGetter level, BlockPos log) {
		BlockPos.MutableBlockPos pos = log.mutable();
		int y = 0;
		while (y < HIGHEST * 2 && isLog(level, pos.setWithOffset(log, 0, y, 0))) {
			y++;
		}
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -3, -2), pos.offset(2, 1, 2))) {
			BlockState state = level.getBlockState(near);
			if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
				return true;
			}
		}
		return false;
	}

	/** The nearest trunk within reach on the ground that can be climbed at least {@code height} blocks. */
	public static Optional<Climb> climbNear(Level level, BlockPos from, int range, int height) {
		for (BlockPos ground : BlockPos.withinBoxByManhattanDistance(from.above(), range, 2, range)) {
			if (!isLog(level, ground)) {
				continue;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos foot = footOf(level, ground.relative(side));
				if (foot == null) {
					continue;
				}
				int up = 0;
				while (up < HIGHEST && isLog(level, foot.above(up + 1).relative(side.getOpposite())) && isOpen(level, foot.above(up + 1))) {
					up++;
				}
				if (up >= height) {
					return Optional.of(new Climb(foot, foot.above(up)));
				}
			}
		}
		return Optional.empty();
	}

	private static BlockPos footOf(Level level, BlockPos beside) {
		for (int down = 0; down <= 3; down++) {
			BlockPos pos = beside.below(down);
			if (!isOpen(level, pos)) {
				return null;
			}
			if (!isOpen(level, pos.below())) {
				return pos.immutable();
			}
		}
		return null;
	}
}
