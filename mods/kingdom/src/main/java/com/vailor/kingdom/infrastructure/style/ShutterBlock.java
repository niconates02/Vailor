package com.vailor.kingdom.infrastructure.style;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs in front of a window. Alone it has two narrow leaves; two side by side have one wide leaf each.
 * Folded back, the leaves lie on the wall beside the window. All shutters of a window move together.
 */
public final class ShutterBlock extends OnWallBlock {
	public enum Leaves implements StringRepresentable {
		SINGLE,
		/** The left one of two, as seen from outside. */
		LEFT,
		RIGHT;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Leaves> LEAVES = EnumProperty.create("leaves", Leaves.class);
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	/** The tallest window, and the longest row of windows, that is looked along. */
	private static final int FAR = 16;

	public ShutterBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(0, 0, 14, 16, 16, 16));
		registerDefaultState(defaultBlockState().setValue(LEAVES, Leaves.SINGLE).setValue(OPEN, false));
	}

	/** New shutters hang open, unless they join some that are shut. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = placed(defaultBlockState(), context).setValue(OPEN, true);
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		for (Direction side : new Direction[] {Direction.UP, Direction.DOWN, left(state), left(state).getOpposite()}) {
			BlockState next = level.getBlockState(pos.relative(side));
			if (belongs(state, next)) {
				state = state.setValue(OPEN, next.getValue(OPEN));
				break;
			}
		}
		return state.setValue(LEAVES, leaves(state, level, pos));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos nextPos, BlockState next, RandomSource random) {
		return side.getAxis() == left(state).getAxis() ? state.setValue(LEAVES, leaves(state, level, pos)) : state;
	}

	private static Direction left(BlockState state) {
		return state.getValue(FACING).getClockWise();
	}

	private boolean belongs(BlockState state, BlockState next) {
		return next.is(this) && next.getValue(FACING) == state.getValue(FACING);
	}

	/** In a row they pair up from the left. */
	private Leaves leaves(BlockState state, BlockGetter level, BlockPos pos) {
		Direction left = left(state);
		int before = 0;
		while (before < FAR && belongs(state, level.getBlockState(pos.relative(left, before + 1)))) {
			before++;
		}
		if (before % 2 == 1) {
			return Leaves.RIGHT;
		}
		return belongs(state, level.getBlockState(pos.relative(left.getOpposite()))) ? Leaves.LEFT : Leaves.SINGLE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			boolean open = !state.getValue(OPEN);
			move(state, level, pos, open);
			Leaves leaves = state.getValue(LEAVES);
			if (leaves != Leaves.SINGLE) {
				BlockPos other = pos.relative(leaves == Leaves.LEFT ? left(state).getOpposite() : left(state));
				if (belongs(state, level.getBlockState(other))) {
					move(state, level, other, open);
				}
			}
			level.playSound(null, pos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.1F + level.getRandom().nextFloat() * 0.1F);
			level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}
		return InteractionResult.SUCCESS;
	}

	/** The whole height of the window. */
	private void move(BlockState state, Level level, BlockPos pos, boolean open) {
		for (int up : new int[] {1, -1}) {
			for (int i = up > 0 ? 0 : 1; i < FAR && belongs(state, level.getBlockState(pos.above(i * up))); i++) {
				BlockPos at = pos.above(i * up);
				level.setBlock(at, level.getBlockState(at).setValue(OPEN, open), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return state.getValue(OPEN) && type != PathComputationType.WATER;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LEAVES, OPEN);
	}
}
