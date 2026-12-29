package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A box that takes a shaft round a corner. */
public final class CornerBlock extends DriveBlock {
	/** The two sides that shafts join. */
	public enum Bend implements StringRepresentable {
		DOWN_NORTH(Direction.DOWN, Direction.NORTH),
		DOWN_SOUTH(Direction.DOWN, Direction.SOUTH),
		DOWN_WEST(Direction.DOWN, Direction.WEST),
		DOWN_EAST(Direction.DOWN, Direction.EAST),
		UP_NORTH(Direction.UP, Direction.NORTH),
		UP_SOUTH(Direction.UP, Direction.SOUTH),
		UP_WEST(Direction.UP, Direction.WEST),
		UP_EAST(Direction.UP, Direction.EAST),
		NORTH_WEST(Direction.NORTH, Direction.WEST),
		NORTH_EAST(Direction.NORTH, Direction.EAST),
		SOUTH_WEST(Direction.SOUTH, Direction.WEST),
		SOUTH_EAST(Direction.SOUTH, Direction.EAST);

		private final Direction one;
		private final Direction other;

		Bend(Direction one, Direction other) {
			this.one = one;
			this.other = other;
		}

		public Direction one() {
			return one;
		}

		public Direction other() {
			return other;
		}

		public static Bend of(Direction a, Direction b) {
			for (Bend bend : values()) {
				if ((bend.one == a && bend.other == b) || (bend.one == b && bend.other == a)) {
					return bend;
				}
			}
			throw new IllegalArgumentException(a + " and " + b + " are in one line");
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Bend> BEND = EnumProperty.create("bend", Bend.class);
	private static final VoxelShape BOX = Block.box(2, 2, 2, 14, 14, 14);

	public CornerBlock(BlockBehaviour.Properties properties) {
		super(properties, TurningBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(BEND, Bend.DOWN_NORTH));
	}

	@Override
	public Part partOf(BlockState state) {
		Bend bend = state.getValue(BEND);
		return Part.corner(Sides.of(bend.one), Sides.of(bend.other));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return BOX;
	}

	/** Joins what was clicked, and bends towards the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction joined = context.getClickedFace().getOpposite();
		Direction bend = joined.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
		for (Direction looking : context.getNearestLookingDirections()) {
			if (looking.getAxis() != joined.getAxis()) {
				bend = looking.getOpposite();
				break;
			}
		}
		return defaultBlockState().setValue(BEND, Bend.of(joined, bend));
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		Bend bend = state.getValue(BEND);
		return state.setValue(BEND, Bend.of(rotation.rotate(bend.one), rotation.rotate(bend.other)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		Bend bend = state.getValue(BEND);
		return state.setValue(BEND, Bend.of(mirror.mirror(bend.one), mirror.mirror(bend.other)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BEND);
	}
}
