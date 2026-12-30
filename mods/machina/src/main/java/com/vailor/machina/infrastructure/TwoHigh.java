package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** What machines two blocks high have in common. All that such a machine is and holds belongs to its lower half. */
public final class TwoHigh {
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	private static final int TICKS_BETWEEN_LOOKS = 20;

	private TwoHigh() {
	}

	public static boolean isUpper(BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.UPPER;
	}

	/** Where the lower half is, seen from either. */
	public static BlockPos foot(BlockState state, BlockPos pos) {
		return isUpper(state) ? pos.below() : pos;
	}

	public static boolean fits(BlockPlaceContext context) {
		BlockPos above = context.getClickedPos().above();
		return above.getY() <= context.getLevel().getMaxY() && context.getLevel().getBlockState(above).canBeReplaced(context);
	}

	public static void raise(Level level, BlockPos pos, BlockState lower) {
		level.setBlockAndUpdate(pos.above(), lower.setValue(HALF, DoubleBlockHalf.UPPER));
	}

	/** Machines from before they were two high, and those that a command set, grow their upper half when there is room. */
	public static void complete(Level level, BlockPos pos, BlockState lower) {
		if (Math.floorMod(level.getGameTime() + pos.asLong(), TICKS_BETWEEN_LOOKS) == 0 && pos.getY() < level.getMaxY() && level.getBlockState(pos.above()).isAir()) {
			raise(level, pos, lower);
		}
	}

	/** Neither half stands without the other. Only where there never was room for the upper half, under a hopper say, does the lower stand alone. */
	public static boolean isTorn(BlockState state, Direction towards, BlockState other) {
		if (isUpper(state)) {
			return towards == Direction.DOWN && !(other.is(state.getBlock()) && !isUpper(other));
		}
		return towards == Direction.UP && other.isAir();
	}

	/** Only the lower half has loot, so it must go without any if the upper is broken by somebody who gets none. */
	public static void broken(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && isUpper(state) && (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state))
				&& level.getBlockState(pos.below()).is(state.getBlock())) {
			level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
	}
}
