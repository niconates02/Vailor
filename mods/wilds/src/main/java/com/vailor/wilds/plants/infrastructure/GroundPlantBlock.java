package com.vailor.wilds.plants.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Undergrowth, shrubs and mushrooms. */
public class GroundPlantBlock extends VegetationBlock implements SpreadingPlant {
	private final Ground ground;
	private final VoxelShape shape;

	public GroundPlantBlock(Ground ground, int width, int height, Properties properties) {
		super(properties);
		this.ground = ground;
		this.shape = Block.column(width, 0, height);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return ground.holds(state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape.move(state.getOffset(pos));
	}
}
