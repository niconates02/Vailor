package com.vailor.dread.infrastructure.sign;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A trace that hangs from a tree. */
final class HangingSignBlock extends SignBlock {
	private static final VoxelShape SHAPE = Block.column(10, 2, 16);

	HangingSignBlock(Properties properties) {
		super(properties);
	}

	@Override
	@Nullable BlockState fitTo(LevelReader level, BlockPos pos, Direction heading) {
		BlockState state = defaultBlockState().setValue(FACING, heading);
		return canSurvive(state, level, pos) ? state : null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState above = level.getBlockState(pos.above());
		return above.is(BlockTags.LEAVES) || above.is(BlockTags.LOGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
