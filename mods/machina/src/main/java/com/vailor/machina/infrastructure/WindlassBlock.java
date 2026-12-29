package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A drum on the shaft with a rope. A redstone signal makes it wind the other way. */
public final class WindlassBlock extends DriveBlock {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public WindlassBlock(BlockBehaviour.Properties properties) {
		super(properties, WindlassBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(POWERED, false));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.shaft(Sides.of(state.getValue(AXIS)));
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server)) {
			return null;
		}
		return (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof WindlassBlockEntity windlass) {
				windlass.serverTick(server);
			}
		};
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	/** Its shaft runs across the view, or continues the block it was set against. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction.Axis against = context.getClickedFace().getAxis();
		return defaultBlockState()
				.setValue(AXIS, against.isHorizontal() ? against : context.getHorizontalDirection().getClockWise().getAxis())
				.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		boolean signal = level.hasNeighborSignal(pos);
		if (!level.isClientSide() && signal != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
		}
	}

	/** Sneaking lets go, so that the rope takes hold again of what is there now. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && !level.isClientSide()
				&& level.getBlockEntity(pos) instanceof WindlassBlockEntity windlass) {
			windlass.letGo();
		}
		return super.useWithoutItem(state, level, pos, player, hit);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		boolean turned = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
		return turned ? state.cycle(AXIS) : state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, POWERED);
	}
}
