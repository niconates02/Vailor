package com.vailor.dread.infrastructure.sign;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A trace on the ground, or on the thin snow that covers it. */
public final class GroundSignBlock extends SignBlock {
	/** It is in the block above a single layer of snow, and drawn down on the snow. */
	public static final BooleanProperty ON_SNOW = BooleanProperty.create("on_snow");
	private static final VoxelShape FLAT = Block.column(14, 0, 1);
	private static final VoxelShape FLAT_ON_SNOW = Block.column(14, -14, -13);

	private final @Nullable TagKey<Block> ground;

	/** @param ground what it can be left in, or null for anything solid */
	GroundSignBlock(@Nullable TagKey<Block> ground, Properties properties) {
		super(properties);
		this.ground = ground;
		registerDefaultState(defaultBlockState().setValue(ON_SNOW, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ON_SNOW);
	}

	@Override
	@Nullable BlockState fitTo(LevelReader level, BlockPos pos, Direction heading) {
		BlockState state = defaultBlockState().setValue(FACING, heading).setValue(ON_SNOW, isThinSnow(level.getBlockState(pos.below())));
		return canSurvive(state, level, pos) ? state : null;
	}

	private static boolean isThinSnow(BlockState below) {
		return below.is(Blocks.SNOW) && below.getValue(SnowLayerBlock.LAYERS) == 1;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		if (state.getValue(ON_SNOW)) {
			return isThinSnow(below);
		}
		return below.isFaceSturdy(level, pos.below(), Direction.UP) && (ground == null || below.is(ground));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(ON_SNOW) ? FLAT_ON_SNOW : FLAT;
	}
}
