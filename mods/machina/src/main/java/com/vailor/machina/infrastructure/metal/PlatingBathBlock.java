package com.vailor.machina.infrastructure.metal;

import com.vailor.core.game.FireStand;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A tub of liquid tin, nickel, silver or gold under a beam with a hook, on which finished gear hangs. It is lit while the metal is hot. */
public final class PlatingBathBlock extends BaseEntityBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Shapes.join(Block.box(1, 0, 2, 15, 10, 14), Block.box(2.5, 2, 3.5, 13.5, 10, 12.5), BooleanOp.ONLY_FIRST),
			Block.box(0, 0, 6.5, 1, 16, 9.5), Block.box(15, 0, 6.5, 16, 16, 9.5)));

	public PlatingBathBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FireStand.STAND, false).setValue(FACING, Direction.NORTH));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PlatingBathBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel server ? (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof PlatingBathBlockEntity bath) {
				bath.serverTick(server);
			}
		} : null;
	}

	/** Puts in one ingot, or hangs a piece of gear on the hook. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (Coats.of(stack).isEmpty() && !stack.is(Coats.PLATEABLE) || !(level.getBlockEntity(pos) instanceof PlatingBathBlockEntity bath)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			if (bath.put(stack.copyWithCount(1))) {
				stack.consume(1, player);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
				player.sendOverlayMessage(bath.report());
			} else {
				player.sendOverlayMessage(Component.translatable("plating.vailor_machina.bath.not_now").append(" ").append(bath.report()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Takes a finished piece, or tells how things stand. Sneaking takes out whatever is in it. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlatingBathBlockEntity bath) {
			player.sendOverlayMessage(bath.useBy(player));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
		double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
		if (random.nextInt(3) == 0) {
			level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.7, z, 0, 0.02, 0);
		}
		if (random.nextInt(50) == 0) {
			level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.8, z, 0, 0, 0);
			level.playLocalSound(x, pos.getY() + 0.8, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.2F, 0.9F + random.nextFloat() * 0.2F, false);
		}
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return FireStand.over(defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState there,
			RandomSource random) {
		return FireStand.changed(super.updateShape(state, level, ticks, pos, side, next, there, random), level, pos, side);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
		FireStand.placed(state, level, pos);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** How much metal is in it, or full while a finished piece hangs on the hook. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof PlatingBathBlockEntity bath ? signal(bath) : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT, FACING, FireStand.STAND);
	}

	private static int signal(PlatingBathBlockEntity bath) {
		return bath.getItem(PlatingBathBlockEntity.DONE).isEmpty() ? bath.getItem(PlatingBathBlockEntity.METAL).getCount() : 15;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
