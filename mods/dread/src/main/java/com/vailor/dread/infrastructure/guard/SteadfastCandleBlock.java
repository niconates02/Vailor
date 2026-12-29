package com.vailor.dread.infrastructure.guard;

import com.vailor.dread.infrastructure.DreadItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A light that has no way to be out: not in rain, not under water, not for a Snuffwick. It is not one of the
 * game's candles, so nothing that puts those out knows it. Whoever sits by it calms down sooner.
 */
public final class SteadfastCandleBlock extends Block implements SimpleWaterloggedBlock {
	public static final int LIGHT = 12;
	/** How far its calm goes, to every side. */
	public static final int REACH = 8;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final VoxelShape SHAPE = Block.column(5, 0, 9);

	public SteadfastCandleBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
	}

	/** Sections of the world without one say so at once, and nothing is loaded for this. */
	public static boolean isNear(Level level, BlockPos pos) {
		return SectionPos.betweenClosedStream(SectionPos.blockToSectionCoord(pos.getX() - REACH), SectionPos.blockToSectionCoord(pos.getY() - REACH),
				SectionPos.blockToSectionCoord(pos.getZ() - REACH), SectionPos.blockToSectionCoord(pos.getX() + REACH),
				SectionPos.blockToSectionCoord(pos.getY() + REACH), SectionPos.blockToSectionCoord(pos.getZ() + REACH))
				.anyMatch(section -> isIn(level, section, pos));
	}

	private static boolean isIn(Level level, SectionPos at, BlockPos pos) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(at.x(), at.z());
		if (chunk == null || level.isOutsideBuildHeight(at.minBlockY())) {
			return false;
		}
		LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(at.y()));
		if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(DreadItems.STEADFAST_CANDLE))) {
			return false;
		}
		for (BlockPos near : BlockPos.betweenClosed(Math.max(at.minBlockX(), pos.getX() - REACH), Math.max(at.minBlockY(), pos.getY() - REACH),
				Math.max(at.minBlockZ(), pos.getZ() - REACH), Math.min(at.maxBlockX(), pos.getX() + REACH), Math.min(at.maxBlockY(), pos.getY() + REACH),
				Math.min(at.maxBlockZ(), pos.getZ() + REACH))) {
			if (section.getBlockState(near.getX() & 15, near.getY() & 15, near.getZ() & 15).is(DreadItems.STEADFAST_CANDLE)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(WATERLOGGED, context.getClickedFluidState().isSourceOfType(Fluids.WATER));
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return Block.canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
