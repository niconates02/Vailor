package com.vailor.machina.infrastructure;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A piece of a windmill arm. While its mill runs it is rigged: the hub draws it turning, and the
 * block itself is unseen and lets things through, but can still be broken where it was built.
 */
public final class SailBlock extends Block {
	/** The way through the sail, along the mill's shaft. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Whether its beam stands up or lies across. */
	public static final BooleanProperty UPRIGHT = BooleanProperty.create("upright");
	public static final BooleanProperty RIGGED = BooleanProperty.create("rigged");
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Block.box(0, 0, 6, 16, 16, 10));

	private final @Nullable DyeColor color;

	/** @param color its dye, or nothing for plain canvas */
	public SailBlock(BlockBehaviour.Properties properties, @Nullable DyeColor color) {
		super(properties);
		this.color = color;
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(UPRIGHT, true).setValue(RIGGED, false));
	}

	public Optional<DyeColor> color() {
		return Optional.ofNullable(color);
	}

	/** Continues the arm it is set against, or starts one on a hub. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
		Direction.Axis through = context.getHorizontalDirection().getAxis();
		boolean upright = true;
		if (against.getBlock() instanceof MillHubBlock) {
			through = against.getValue(MillHubBlock.FACING).getAxis();
		} else if (against.getBlock() instanceof SailBlock) {
			through = against.getValue(AXIS);
			upright = against.getValue(UPRIGHT);
		}
		if (face.getAxis() != through) {
			upright = face.getAxis() == Direction.Axis.Y;
		}
		return defaultBlockState().setValue(AXIS, through).setValue(UPRIGHT, upright);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return state.getValue(RIGGED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(RIGGED) ? Shapes.empty() : getShape(state, level, pos, context);
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(RIGGED);
	}

	/** Comes back into sight if its hub went away while this chunk was not loaded. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (MillHubBlockEntity.nobodyTurns(level, pos, state)) {
			level.setBlock(pos, state.setValue(RIGGED, false), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
		Direction.Axis other = state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		return quarter ? state.setValue(AXIS, other) : state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, UPRIGHT, RIGGED);
	}
}
