package com.vailor.dread.infrastructure.sign;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A trace of a horror. It is in nobody's way, gives nothing, and fades by itself in about a day. */
public abstract class SignBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final int FAINTEST = 2;
	/** 0 is fresh. */
	public static final IntegerProperty FADE = IntegerProperty.create("fade", 0, FAINTEST);
	/** Leaves the neighbours, and whatever watches them, in peace. */
	static final int QUIETLY = UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE;
	/** Random ticks come about once in 68 seconds, so each of the three stages lasts some seven minutes. */
	private static final int TICKS_PER_STAGE = 6;

	SignBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FADE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, FADE);
	}

	/** How this trace would sit in a place, or null if it cannot. Says nothing about whether the place is free. */
	abstract @Nullable BlockState fitTo(LevelReader level, BlockPos pos, Direction heading);

	@Override
	protected abstract boolean canSurvive(BlockState state, LevelReader level, BlockPos pos);

	@Override
	protected abstract VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context);

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
		return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextInt(TICKS_PER_STAGE) == 0) {
			int fade = state.getValue(FADE);
			level.setBlock(pos, fade == FAINTEST ? Blocks.AIR.defaultBlockState() : state.setValue(FADE, fade + 1), QUIETLY);
		}
	}
}
