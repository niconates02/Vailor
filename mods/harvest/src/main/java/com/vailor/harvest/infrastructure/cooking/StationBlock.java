package com.vailor.harvest.infrastructure.cooking;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block you cook at by hand. Using food on it puts food in; an empty hand takes food out. */
abstract class StationBlock<S extends StationBlockEntity> extends BaseEntityBlock {
	static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	private final Class<S> station;
	private final BiFunction<BlockPos, BlockState, S> factory;
	private final VoxelShape shape;

	StationBlock(Class<S> station, BiFunction<BlockPos, BlockState, S> factory, VoxelShape shape,
			BlockBehaviour.Properties properties) {
		super(properties);
		this.station = station;
		this.factory = factory;
		this.shape = shape;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	/** Runs on the server with something in hand. PASS means the item has no use here. */
	abstract InteractionResult useItem(ServerLevel level, BlockPos pos, S station, Player player, InteractionHand hand, ItemStack held);

	/** Runs on the server with nothing useful in hand. */
	abstract void useHand(ServerLevel level, BlockPos pos, S station, Player player);

	@Override
	protected final InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (held.isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		if (!station.isInstance(level.getBlockEntity(pos))) {
			return InteractionResult.PASS;
		}
		InteractionResult result = useItem(serverLevel, pos, station.cast(level.getBlockEntity(pos)), player, hand, held);
		return result.consumesAction() ? result : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected final InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && station.isInstance(level.getBlockEntity(pos))) {
			useHand(serverLevel, pos, station.cast(level.getBlockEntity(pos)), player);
		}
		return InteractionResult.SUCCESS;
	}

	static void say(Player player, String message, Object... arguments) {
		player.sendOverlayMessage(Component.translatable("message.vailor_harvest." + message, arguments));
	}

	static void sound(Level level, BlockPos pos, SoundEvent sound, float pitch) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, pitch);
	}

	/** A wisp rising from the food. Client only. */
	static void rise(Level level, BlockPos pos, RandomSource random, ParticleOptions particle, double height) {
		level.addParticle(particle, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + height,
				pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.02, 0.0);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return factory.apply(pos, state);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
