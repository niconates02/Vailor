package com.vailor.dread.infrastructure.sign;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A trace on a wall. It faces away from the wall, and never sits on a door, which moves. */
final class WallSignBlock extends SignBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(14, 15, 16));

	WallSignBlock(Properties properties) {
		super(properties);
	}

	@Override
	@Nullable BlockState fitTo(LevelReader level, BlockPos pos, Direction heading) {
		Direction side = heading;
		for (int i = 0; i < 4; i++) {
			BlockState state = defaultBlockState().setValue(FACING, side);
			if (canSurvive(state, level, pos)) {
				return state;
			}
			side = side.getClockWise();
		}
		return null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction away = state.getValue(FACING);
		BlockPos wall = pos.relative(away.getOpposite());
		BlockState behind = level.getBlockState(wall);
		return !(behind.getBlock() instanceof DoorBlock) && behind.isFaceSturdy(level, wall, away);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}
}
