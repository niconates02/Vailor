package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The middle of a windmill. Its arms go on its four edges, the shaft on its back. Arms of sails turn by
 * themselves; arms of ordinary blocks when a player says so with an empty hand on the hub.
 */
public final class MillHubBlock extends SourceBlock {
	/** The way the sails look, into the open. */
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape BOX = Block.box(1, 1, 1, 15, 15, 15);

	public MillHubBlock(BlockBehaviour.Properties properties) {
		super(properties, MillHubBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.end(Sides.of(state.getValue(FACING).getOpposite()));
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof MillHubBlockEntity hub) {
				hub.clientTick(tickLevel);
			}
		} : super.getTicker(level, state, type);
	}

	/** Sets a self-built mill going or at rest. Sneaking only asks how it is doing. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isShiftKeyDown() || !player.mayBuild() || !player.getMainHandItem().isEmpty()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof MillHubBlockEntity hub) {
			player.sendOverlayMessage(hub.used(server, player));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return BOX;
	}

	/** On the end of a shaft it faces away from it, otherwise towards the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		return defaultBlockState().setValue(FACING,
				face.getAxis() == Direction.Axis.Y ? context.getHorizontalDirection().getOpposite() : face);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
