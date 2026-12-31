package com.vailor.wilds.reef.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An empty shell on the ground. Its model lies in one of four directions, chosen by the place. */
public final class SeashellBlock extends SeaFindBlock {
	private final VoxelShape shape;

	public SeashellBlock(int width, int height, Properties properties) {
		super(properties);
		shape = Block.column(width, 0, height);
		registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, true));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}
}
