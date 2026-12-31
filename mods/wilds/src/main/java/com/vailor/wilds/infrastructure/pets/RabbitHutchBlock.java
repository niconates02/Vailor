package com.vailor.wilds.infrastructure.pets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Two blocks wide, with straw and one gate over the whole front. A rabbit lives in each half. */
public final class RabbitHutchBlock extends PetHouseBlock {
	/** The half on the right of whoever stands before it. The other one is the one that was placed, and drops the hutch. */
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	private static final VoxelShape OUTLINE = Block.column(16, 0, 15);
	private static final double STRAW = 3 / 16.0;
	private static final VoxelShape FLOOR = Block.column(16, 0, 3);

	public RabbitHutchBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(RIGHT, false));
	}

	/** Where the other half is. */
	private static Direction other(BlockState state) {
		// Seen from the front, right is anticlockwise of the way it faces.
		Direction right = state.getValue(FACING).getCounterClockWise();
		return state.getValue(RIGHT) ? right.getOpposite() : right;
	}

	private boolean isOtherHalf(BlockState state, BlockState beside) {
		return beside.is(this) && beside.getValue(FACING) == state.getValue(FACING) && beside.getValue(RIGHT) != state.getValue(RIGHT);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		BlockPos beside = context.getClickedPos().relative(other(state));
		return context.getLevel().getBlockState(beside).canBeReplaced(context) && context.getLevel().getWorldBorder().isWithinBounds(beside)
				? state : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		level.setBlockAndUpdate(pos.relative(other(state)), state.setValue(RIGHT, true));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighbour, BlockState beside, RandomSource random) {
		if (side != other(state)) {
			return super.updateShape(state, level, ticks, pos, side, neighbour, beside, random);
		}
		return isOtherHalf(state, beside) ? state.setValue(OPEN, beside.getValue(OPEN)) : Blocks.AIR.defaultBlockState();
	}

	/** In creative mode the half that drops the hutch goes first, without a drop. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(RIGHT)) {
			BlockPos beside = pos.relative(other(state));
			if (isOtherHalf(state, level.getBlockState(beside))) {
				level.setBlock(beside, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public int room() {
		return 1;
	}

	/** A little towards the back wall, so that nose and feet stay behind the gate. */
	@Override
	public Vec3 place(BlockState state, BlockPos pos, int index, int of) {
		return Vec3.atBottomCenterOf(pos).add(state.getValue(FACING).getUnitVec3().scale(-0.04)).add(0, STRAW, 0);
	}

	@Override
	VoxelShape floor(BlockState state) {
		return FLOOR;
	}

	@Override
	SoundEvent creak(boolean open) {
		return open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return OUTLINE;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(RIGHT);
	}
}
