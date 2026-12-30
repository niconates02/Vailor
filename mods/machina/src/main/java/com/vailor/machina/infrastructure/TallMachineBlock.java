package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

/** A machine two blocks high, with its shaft in the lower half. Hoppers and hands may use either. */
public abstract class TallMachineBlock extends MachineBlock implements WorldlyContainerHolder {
	protected TallMachineBlock(BlockBehaviour.Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> factory) {
		super(properties, factory);
		registerDefaultState(defaultBlockState().setValue(TwoHigh.HALF, DoubleBlockHalf.LOWER));
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return TwoHigh.isUpper(state) ? null : super.newBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		BlockEntityTicker<T> works = super.getTicker(level, state, type);
		return works == null || !(level instanceof ServerLevel) ? works : (tickLevel, pos, tickState, entity) -> {
			works.tick(tickLevel, pos, tickState, entity);
			TwoHigh.complete(tickLevel, pos, tickLevel.getBlockState(pos));
		};
	}

	@Override
	public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return level.getBlockEntity(TwoHigh.foot(state, pos)) instanceof MachineBlockEntity machine ? machine : null;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return TwoHigh.fits(context) ? super.getStateForPlacement(context) : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		TwoHigh.raise(level, pos, state);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction towards, BlockPos otherPos,
			BlockState other, RandomSource random) {
		return TwoHigh.isTorn(state, towards, other) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, towards, otherPos, other, random);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		TwoHigh.broken(level, pos, state, player);
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		BlockPos foot = TwoHigh.foot(state, pos);
		return signal(level.getBlockState(foot), level, foot, direction);
	}

	/** What a comparator reads, asked of the lower half. */
	protected int signal(BlockState state, Level level, BlockPos foot, Direction direction) {
		return super.getAnalogOutputSignal(state, level, foot, direction);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TwoHigh.HALF);
	}
}
