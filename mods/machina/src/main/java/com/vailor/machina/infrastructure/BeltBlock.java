package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A belt over a shaft that lies across it. It runs whichever way the shaft rolls it; the way it faces
 * only says which way a slope climbs. Belts placed a step up or down from another make a slope.
 */
public final class BeltBlock extends DriveBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty RISING = BooleanProperty.create("rising");
	private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 11, 16);
	/** Steps so low that riding up them is smooth. */
	private static final Map<Direction, VoxelShape> SLOPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 14, 16, 12, 16), Block.box(0, 0, 12, 16, 14, 14), Block.box(0, 0, 10, 16, 16, 12), Block.box(0, 0, 8, 16, 18, 10),
			Block.box(0, 0, 6, 16, 20, 8), Block.box(0, 0, 4, 16, 22, 6), Block.box(0, 0, 2, 16, 24, 4), Block.box(0, 0, 0, 16, 26, 2)));

	public BeltBlock(BlockBehaviour.Properties properties) {
		super(properties, BeltBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RISING, false));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.belt(Sides.of(state.getValue(FACING)), state.getValue(RISING));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(RISING) ? SLOPES.get(state.getValue(FACING)) : FLAT;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof BeltBlockEntity belt) {
				if (tickLevel instanceof ServerLevel server) {
					belt.serverTick(server);
				} else {
					belt.clientTick();
				}
			}
		};
	}

	/** Climbs to a belt that ends one step higher before or behind it. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction looking = context.getHorizontalDirection();
		for (Direction way : new Direction[] {looking, looking.getOpposite()}) {
			BlockPos ahead = context.getClickedPos().relative(way);
			if (!isLevelBelt(context.getLevel(), ahead, way) && isLevelBelt(context.getLevel(), ahead.above(), way)) {
				return defaultBlockState().setValue(FACING, way).setValue(RISING, true);
			}
		}
		return defaultBlockState().setValue(FACING, looking);
	}

	/** Whether a belt lies here whose near end is at the height of its own block. */
	private static boolean isLevelBelt(BlockGetter level, BlockPos pos, Direction from) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof BeltBlock && state.getValue(FACING).getAxis() == from.getAxis()
				&& !(state.getValue(RISING) && state.getValue(FACING) == from.getOpposite());
	}

	/** A belt that ended one step below the new one now climbs to it. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level.isClientSide() || oldState.is(this)) {
			return;
		}
		Direction facing = state.getValue(FACING);
		for (Direction way : new Direction[] {facing, facing.getOpposite()}) {
			if (state.getValue(RISING) && way == facing) {
				continue;
			}
			BlockPos below = pos.relative(way).below();
			BlockState foot = level.getBlockState(below);
			Direction towardsUs = way.getOpposite();
			if (foot.is(this) && !foot.getValue(RISING) && foot.getValue(FACING).getAxis() == facing.getAxis()
					&& !isLevelBelt(level, pos.relative(way), way) && !isLevelBelt(level, pos.below(), towardsUs)) {
				level.setBlockAndUpdate(below, foot.setValue(FACING, towardsUs).setValue(RISING, true));
			}
		}
	}

	/** Anything can be laid on the belt, except what is used to build more of the works. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty() || stack.getItem() instanceof BlockItem item && item.getBlock() instanceof DriveBlock
				|| !(level.getBlockEntity(pos) instanceof BeltBlockEntity belt)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide() && belt.put(stack, belt.placeOf(hit.getLocation().x, hit.getLocation().z))) {
			if (!player.hasInfiniteMaterials()) {
				player.setItemInHand(hand, ItemStack.EMPTY);
			}
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 0.9F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof BeltBlockEntity belt && !belt.bed().isEmpty()) {
			if (!level.isClientSide()) {
				if (belt.bed().held()) {
					player.sendOverlayMessage(belt.report());
				}
				Optional<ItemStack> taken = belt.takeNearest(belt.placeOf(hit.getLocation().x, hit.getLocation().z));
				taken.ifPresent(stack -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
			}
			return InteractionResult.SUCCESS;
		}
		return super.useWithoutItem(state, level, pos, player, hit);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (!level.isClientSide() && entity instanceof ItemEntity item && level.getBlockEntity(pos) instanceof BeltBlockEntity belt) {
			belt.catchItem(item);
		}
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, RISING);
	}
}
