package com.vailor.wilds.plants.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class TallWildFlowerBlock extends TallFlowerBlock {
	private final Ground ground;

	public TallWildFlowerBlock(Ground ground, Properties properties) {
		super(properties);
		this.ground = ground;
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return ground.holds(state);
	}
}
