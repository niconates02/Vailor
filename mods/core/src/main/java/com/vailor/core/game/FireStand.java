package com.vailor.core.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** The iron legs that hold a pot over an open fire. They reach down into the block of the fire, so the pot has to know what is below it. */
public final class FireStand {
	public static final BooleanProperty STAND = BooleanProperty.create("stand");

	private FireStand() {
	}

	/** The state with legs if there is an open fire below, and without if there is not. A furnace or a block of magma carries a pot by itself. */
	public static BlockState over(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return state.setValue(STAND, below.is(BlockTags.CAMPFIRES) || below.is(BlockTags.FIRE));
	}

	/** For a block's {@code updateShape}. */
	public static BlockState changed(BlockState state, LevelReader level, BlockPos pos, Direction side) {
		return side == Direction.DOWN ? over(state, level, pos) : state;
	}

	/** For a block's {@code onPlace}: whoever put it there, a player or a command. */
	public static void placed(BlockState state, Level level, BlockPos pos) {
		BlockState right = over(state, level, pos);
		if (!level.isClientSide() && right != state) {
			level.setBlockAndUpdate(pos, right);
		}
	}
}
