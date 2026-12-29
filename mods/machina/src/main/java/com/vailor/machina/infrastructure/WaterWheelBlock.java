package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wheel three blocks across on a level shaft. The block is its middle; its rim needs the eight around it. */
public final class WaterWheelBlock extends SourceBlock {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	private static final Map<Direction.Axis, VoxelShape> SHAPES =
			Shapes.rotateHorizontalAxis(Shapes.or(Block.box(6, 6, 0, 10, 10, 16), Block.box(0, 0, 2, 16, 16, 14)));

	public WaterWheelBlock(BlockBehaviour.Properties properties) {
		super(properties, WaterWheelBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.shaft(Sides.of(state.getValue(AXIS)));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	/** On the end of a shaft it lies along it; on the ground it faces the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction.Axis face = context.getClickedFace().getAxis();
		return defaultBlockState().setValue(AXIS, face == Direction.Axis.Y ? context.getHorizontalDirection().getAxis() : face);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
		Direction.Axis other = state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		return quarter ? state.setValue(AXIS, other) : state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}
}
