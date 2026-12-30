package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Bloomery;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A brick stack two blocks high: a hearth with a shaft on it. All that is in it belongs to the hearth. */
public final class BloomeryBlock extends BaseEntityBlock implements WorldlyContainerHolder {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** Finished metal lies in the hearth. */
	public static final BooleanProperty DONE = BooleanProperty.create("done");
	/** What can be seen in the shaft: odd with charcoal on top, even with ore. */
	public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 0, 2 * Bloomery.MOST_CHARCOAL);
	private static final VoxelShape SHAFT = Shapes.join(Block.box(1, 0, 1, 15, 16, 15), Block.box(4, 4, 4, 12, 16, 12), BooleanOp.ONLY_FIRST);

	public BloomeryBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(LIT, false)
				.setValue(DONE, false).setValue(LAYERS, 0));
	}

	/** The hearth of the bloomery that either half belongs to. */
	static Optional<BloomeryBlockEntity> at(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BloomeryBlock)) {
			return Optional.empty();
		}
		return level.getBlockEntity(state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below()) instanceof BloomeryBlockEntity hearth
				? Optional.of(hearth) : Optional.empty();
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new BloomeryBlockEntity(pos, state) : null;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel server ? (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof BloomeryBlockEntity hearth) {
				hearth.serverTick(server);
			}
		} : null;
	}

	@Override
	public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return at(level, pos).orElse(null);
	}

	/** Fire lights it, charcoal and ore go in by turns. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		boolean igniter = stack.is(ItemTags.CREEPER_IGNITERS);
		if (!igniter && !stack.is(Items.CHARCOAL) && !stack.is(Items.COAL) && MetalItems.rawOf(stack).isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BloomeryBlockEntity hearth = at(level, pos).orElse(null);
		if (hearth == null) {
			return InteractionResult.PASS;
		}
		if (igniter) {
			if (hearth.light()) {
				level.playSound(null, pos, stack.isDamageableItem() ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 1);
				if (stack.isDamageableItem()) {
					stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
				} else {
					stack.consume(1, player);
				}
			}
		} else if (hearth.charge(stack.copyWithCount(1))) {
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.7F, 0.9F);
		} else {
			player.sendOverlayMessage(hearth.refusal(stack));
			return InteractionResult.SUCCESS;
		}
		player.sendOverlayMessage(hearth.report());
		return InteractionResult.SUCCESS;
	}

	/** Takes what it made, or tells how things stand. A sneaking player takes an unlit charge out again. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			at(level, pos).ifPresent(hearth -> player.sendOverlayMessage(hearth.useBy(player)));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			for (int i = 0; i < 2; i++) {
				level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, pos.getX() + 0.35 + random.nextDouble() * 0.3,
						pos.getY() + 0.9, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.04, 0);
			}
			return;
		}
		if (random.nextInt(10) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 0.8F, false);
		}
		Direction front = state.getValue(FACING);
		double across = random.nextDouble() * 0.4 - 0.2;
		level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + front.getStepX() * 0.52 + front.getStepZ() * across, pos.getY() + 0.25,
				pos.getZ() + 0.5 + front.getStepZ() * 0.52 + front.getStepX() * across, 0, 0, 0);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? Shapes.block() : SHAFT;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos above = context.getClickedPos().above();
		return above.getY() <= context.getLevel().getMaxY() && context.getLevel().getBlockState(above).canBeReplaced(context)
				? defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()) : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
	}

	/** Neither half stands without the other. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction towards, BlockPos otherPos,
			BlockState other, RandomSource random) {
		DoubleBlockHalf half = state.getValue(HALF);
		if (towards == half.getDirectionToOther() && !(other.is(this) && other.getValue(HALF) != half)) {
			return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, towards, otherPos, other, random);
	}

	/** Only the hearth has loot, so it must go without any if the shaft is broken by somebody who gets none. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && state.getValue(HALF) == DoubleBlockHalf.UPPER && (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state))
				&& level.getBlockState(pos.below()).is(this)) {
			level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** The layers in it, or 15 when there is something to take. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return state.getValue(DONE) ? 15 : state.getValue(LAYERS);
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
		builder.add(FACING, HALF, LIT, DONE, LAYERS);
	}
}
