package com.vailor.wilds.plants.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Bone meal makes the plant spread to a free spot beside it. */
interface SpreadingPlant extends BonemealableBlock {
	@Override
	default boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		return BonemealableBlock.hasSpreadableNeighbourPos(level, pos, state);
	}

	@Override
	default boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	default void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		BonemealableBlock.findSpreadableNeighbourPos(level, pos, state)
				.ifPresent(free -> level.setBlockAndUpdate(free, state));
	}
}
