package com.vailor.dread.infrastructure.guard;

import com.vailor.dread.infrastructure.DreadSource;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hearth salt: dust that is a wall to every horror and nothing to anyone else. Rain and careless feet
 * wear it away, one step at a time, and fresh salt on a worn line makes it whole.
 *
 * <p>The block tag {@code minecraft:pathfinding/drop_down} gives it a path type that horrors are told
 * to plan their way around, and that nobody tries to climb onto. Of the types that do this it is the only
 * one that leaves a gap of one block open. The wall is for those that push on regardless.
 */
public final class HearthSaltBlock extends Block {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	private static final Map<Direction, BooleanProperty> ARMS = Map.of(
			Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST);
	public static final int MOST_WORN = 2;
	public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, MOST_WORN);

	private static final VoxelShape DUST = Block.column(12, 0, 1);
	/** Higher than any of them can step or jump. */
	private static final VoxelShape WALL = Shapes.box(0, 0, 0, 1, 2, 1);
	/** Someone who walks across is in it for about five ticks, so one crossing in ten leaves its mark. */
	private static final int TICKS_UNDERFOOT = 50;
	private static final double MOVING = 1.0E-4;

	public HearthSaltBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
				.setValue(WEST, false).setValue(WEAR, 0));
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof DreadSource && entity instanceof Mob horror) {
				horror.setPathfindingMalus(PathType.DROP_DOWN, -1);
				horror.setPathfindingMalus(PathType.ON_TOP_OF_DROP_DOWN, -1);
			}
		});
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, WEAR);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return DUST;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return context instanceof EntityCollisionContext of && of.getEntity() instanceof DreadSource ? WALL : Shapes.empty();
	}

	// ---- Laying it.

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return state.getValue(WEAR) > 0 && context.getItemInHand().is(asItem());
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return joined(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	/** Reaches out to all salt beside it, also a step up or down. */
	private BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos beside = pos.relative(side);
			state = state.setValue(ARMS.get(side), level.getBlockState(beside).is(this)
					|| level.getBlockState(beside.above()).is(this) || level.getBlockState(beside.below()).is(this));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
		if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return joined(state, level, pos);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			// Salt laid by a command has not looked round yet.
			level.setBlock(pos, joined(state, level, pos), Block.UPDATE_CLIENTS);
			rejoinSteps(level, pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		rejoinSteps(level, pos);
	}

	/** The game tells neighbours on the same level by itself. */
	private void rejoinSteps(LevelAccessor level, BlockPos pos) {
		if (level.isClientSide()) {
			return;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int step = -1; step <= 1; step += 2) {
				BlockPos other = pos.relative(side).above(step);
				BlockState there = level.getBlockState(other);
				if (there.is(this)) {
					level.setBlock(other, joined(there, level, other), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	// ---- Losing it.

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.isRainingAt(pos)) {
			wear(state, level, pos);
		}
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects,
			boolean isPrecise) {
		if (level instanceof ServerLevel serverLevel && entity instanceof LivingEntity && entity.onGround()
				&& !entity.isSteppingCarefully() && entity.getKnownMovement().horizontalDistanceSqr() > MOVING
				&& level.getRandom().nextInt(TICKS_UNDERFOOT) == 0) {
			wear(state, serverLevel, pos);
		}
	}

	private static void wear(BlockState state, ServerLevel level, BlockPos pos) {
		if (state.getValue(WEAR) == MOST_WORN) {
			level.removeBlock(pos, false);
		} else {
			level.setBlock(pos, state.setValue(WEAR, state.getValue(WEAR) + 1), Block.UPDATE_CLIENTS);
		}
	}
}
