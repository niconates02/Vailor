package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Tower;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The top of a blast tower. It keeps nothing itself: whatever falls or is put in belongs to the hearth far below. */
public final class TowerMouthBlock extends Block implements WorldlyContainerHolder {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** How full the shaft looks. */
	public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 3);
	private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), Block.box(3, 4, 3, 13, 16, 13), BooleanOp.ONLY_FIRST);

	public TowerMouthBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FILL, 0));
	}

	/** The hearth below, if this is the mouth of a whole tower. */
	static Optional<TowerHearthBlockEntity> hearth(LevelReader level, BlockPos pos) {
		for (int down = Tower.LOWEST - 1; down < Tower.HIGHEST; down++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos foot = pos.below(down).relative(side);
				if (level.hasChunkAt(foot) && level.getBlockState(foot).getBlock() instanceof TowerHearthBlock
						&& level.getBlockState(foot).getValue(TowerHearthBlock.FACING) == side && level.getBlockEntity(foot) instanceof TowerHearthBlockEntity hearth
						&& hearth.plan().sound() && hearth.plan().height() == down + 1) {
					return Optional.of(hearth);
				}
			}
		}
		return Optional.empty();
	}

	@Override
	public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return hearth(level, pos).orElse(null);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (TowerHearthBlockEntity.nuggetsOf(stack) == 0 && !stack.is(ItemTags.COALS)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			Optional<TowerHearthBlockEntity> hearth = hearth(level, pos);
			ItemStack offered = stack.copy();
			if (hearth.isPresent() && hearth.get().feed(offered)) {
				stack.consume(stack.getCount() - offered.getCount(), player);
				level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.8F, 0.7F);
			}
			player.sendOverlayMessage(told(hearth));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			player.sendOverlayMessage(told(hearth(level, pos)));
		}
		return InteractionResult.SUCCESS;
	}

	private static Component told(Optional<TowerHearthBlockEntity> hearth) {
		return hearth.map(TowerHearthBlockEntity::report).orElseGet(() -> Component.translatable("tower.vailor_machina.no_hearth"));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		for (int i = 0; i < 3; i++) {
			level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, pos.getX() + 0.25 + random.nextDouble() * 0.5,
					pos.getY() + 0.9, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.06, 0);
		}
		level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1,
				pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.07, 0);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** How full the tower is. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return hearth(level, pos).map(TowerHearthBlockEntity::signal).orElse(0);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT, FILL);
	}
}
