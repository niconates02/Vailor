package com.vailor.wilds.reef.infrastructure;

import com.vailor.wilds.reef.domain.ClamCycle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Opens and shuts under water and slowly grows a pearl, which can be taken while it is open. The pearl is part of the
 * living clam: it is lost when the clam is broken, and a clam that is put down again starts without one.
 */
public final class GiantClamBlock extends TurnedSeafloorBlock {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty PEARL = BooleanProperty.create("pearl");
	private static final VoxelShape SHUT_SHAPE = Block.column(14, 0, 10);
	private static final VoxelShape OPEN_SHAPE = Block.column(14, 0, 5);

	public GiantClamBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false)
				.setValue(PEARL, false).setValue(WATERLOGGED, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(OPEN, PEARL);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) ? OPEN_SHAPE : SHUT_SHAPE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
		boolean wet = state.getValue(WATERLOGGED);
		if (wet && !(before.is(this) && before.getValue(WATERLOGGED))) {
			level.scheduleTick(pos, this, ClamCycle.timeUntilItMoves(false, level.getRandom()::nextInt));
		} else if (!wet && state.getValue(OPEN) && level instanceof ServerLevel server) {
			// Not by a tick: the one that is already planned would keep a second one from being accepted.
			move(state, server, pos, false);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(WATERLOGGED)) {
			return;
		}
		boolean open = !state.getValue(OPEN);
		move(state, level, pos, open);
		level.scheduleTick(pos, this, ClamCycle.timeUntilItMoves(open, random::nextInt));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(WATERLOGGED);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (ClamCycle.growsPearl(state.getValue(PEARL), state.getValue(WATERLOGGED), random::nextInt)) {
			level.setBlock(pos, state.setValue(PEARL, true), UPDATE_CLIENTS);
		}
		// A clam that came into the world without its first tick, by a command for example, wakes up here.
		if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, ClamCycle.timeUntilItMoves(state.getValue(OPEN), random::nextInt));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!ClamCycle.givesPearl(state.getValue(PEARL), state.getValue(OPEN))) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel server) {
			// The pearl leaves the clam before it enters the world.
			move(state.setValue(PEARL, false), server, pos, false);
			popResource(server, pos.above(), new ItemStack(ReefContent.PEARL));
			server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (level instanceof ServerLevel server && state.getValue(OPEN) && entity instanceof LivingEntity) {
			move(state, server, pos, false);
		}
		super.stepOn(level, pos, state, entity);
	}

	private static void move(BlockState state, ServerLevel level, BlockPos pos, boolean open) {
		level.setBlock(pos, state.setValue(OPEN, open), UPDATE_CLIENTS);
		SoundEvent sound = open ? SoundEvents.SHULKER_BOX_OPEN : SoundEvents.SHULKER_BOX_CLOSE;
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.2F, 0.5F + level.getRandom().nextFloat() * 0.1F);
	}
}
