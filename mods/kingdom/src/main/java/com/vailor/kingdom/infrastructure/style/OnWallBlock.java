package com.vailor.kingdom.infrastructure.style;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something fixed to the outside of a wall, facing away from it. It stays if the wall goes, so walls can be changed behind it. */
class OnWallBlock extends HorizontalDirectionalBlock {
	private final Map<Direction, VoxelShape> shapes;

	/** @param facingNorth its shape with the wall to the south of it */
	OnWallBlock(BlockBehaviour.Properties properties, VoxelShape facingNorth) {
		super(properties);
		shapes = Shapes.rotateHorizontal(facingNorth);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	static BlockState placed(BlockState state, BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		return state.setValue(FACING, clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return placed(defaultBlockState(), context);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state.getValue(FACING));
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
