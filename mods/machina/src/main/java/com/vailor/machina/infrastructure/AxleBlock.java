package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A shaft, bare or with a wheel on it, lying along one axis. */
public class AxleBlock extends DriveBlock {
	public static final EnumProperty<Direction.Axis> AXIS = RotatedPillarBlock.AXIS;
	private final Part.Teeth teeth;
	private final Map<Direction.Axis, VoxelShape> shapes;

	public AxleBlock(BlockBehaviour.Properties properties, Part.Teeth teeth) {
		super(properties, TurningBlockEntity::new);
		this.teeth = teeth;
		VoxelShape shaft = Block.box(6, 6, 0, 10, 10, 16);
		this.shapes = Shapes.rotateAllAxis(switch (teeth) {
			case NONE -> shaft;
			case SMALL -> Shapes.or(shaft, Block.box(1, 1, 6, 15, 15, 10));
			case LARGE -> Shapes.or(shaft, Block.box(0, 0, 6, 16, 16, 10));
		});
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.gear(Sides.of(state.getValue(AXIS)), teeth);
	}

	public Part.Teeth teeth() {
		return teeth;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state.getValue(AXIS));
	}

	/** Lies along the clicked face, but a gear set against the rim of another lines up with it. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		Direction.Axis axis = face.getAxis();
		BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
		if (teeth != Part.Teeth.NONE && against.getBlock() instanceof AxleBlock wheel && wheel.teeth != Part.Teeth.NONE) {
			axis = against.getValue(AXIS);
		}
		BlockState state = defaultBlockState().setValue(AXIS, axis);
		if (!hasRoom(state, context.getLevel(), context.getClickedPos())) {
			if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
				context.getPlayer().sendOverlayMessage(Component.translatable("drive.vailor_machina.no_room"));
			}
			return null;
		}
		return state;
	}

	/** Whether no wheel nearby would grow into this one. */
	private boolean hasRoom(BlockState state, Level level, BlockPos pos) {
		if (teeth == Part.Teeth.NONE) {
			return true;
		}
		Part part = partOf(state);
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			if (level.isLoaded(near) && level.getBlockState(near).getBlock() instanceof AxleBlock wheel
					&& Part.overlap(part, Sides.of(pos), wheel.partOf(level.getBlockState(near)), Sides.of(near))) {
				return false;
			}
		}
		return true;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return RotatedPillarBlock.rotatePillar(state, rotation);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}
}
