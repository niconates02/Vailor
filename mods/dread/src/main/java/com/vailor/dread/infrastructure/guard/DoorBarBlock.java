package com.vailor.dread.infrastructure.guard;

import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.DreadSounds;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A beam across the inside of a door. Whoever is on its side opens the door as ever, and it swings up out of the
 * way. From the other side nothing opens it: no hand, no creature, no gust of wind, no redstone.
 *
 * <p>It hangs in the block before the door. A door stands at one edge of its own block, so the beam may have to
 * reach into that block to lie against it; then it is {@link #DEEP}.
 */
public final class DoorBarBlock extends Block {
	/** From the bar to its door. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty DEEP = BooleanProperty.create("deep");
	/** The door is open. */
	public static final BooleanProperty LIFTED = BooleanProperty.create("lifted");

	private static final int REACH = 13;

	public DoorBarBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DEEP, false).setValue(LIFTED, false));
	}

	/** A door would open at the click that is meant to bar it, so the bar goes first. */
	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (player.isSpectator() || !stack.is(DreadItems.DOOR_BAR.asItem()) || !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof DoorBlock)) {
				return InteractionResult.PASS;
			}
			InteractionResult result = stack.useOn(new UseOnContext(player, hand, hit));
			return result.consumesAction() ? result : InteractionResult.FAIL;
		});
	}

	/** Whether a bar on the far side of the shut door keeps this one from opening it. Nobody, such as redstone, is always on the far side. */
	public static boolean holds(BlockGetter level, BlockPos pos, BlockState door, @Nullable Entity opener) {
		if (door.getValue(DoorBlock.OPEN)) {
			return false;
		}
		BlockPos lower = door.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
		Direction facing = door.getValue(DoorBlock.FACING);
		for (Direction side : new Direction[] {facing, facing.getOpposite()}) {
			if (!isOnSide(lower, side, opener) && (isBarFrom(level, lower, side) || isBarFrom(level, lower.above(), side))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isBarFrom(BlockGetter level, BlockPos door, Direction side) {
		BlockState state = level.getBlockState(door.relative(side));
		return state.is(DreadItems.DOOR_BAR) && state.getValue(FACING) == side.getOpposite();
	}

	private static boolean isOnSide(BlockPos door, Direction side, @Nullable Entity opener) {
		return opener != null && (opener.getX() - door.getX() - 0.5) * side.getStepX() + (opener.getZ() - door.getZ() - 0.5) * side.getStepZ() > 0;
	}

	/** Somebody tried. */
	public static void rattle(@Nullable Player by, Level level, BlockPos pos) {
		level.playSound(by, pos, DreadSounds.DOOR_BAR_HOLD, SoundSource.BLOCKS, 1, 0.9F + 0.2F * level.getRandom().nextFloat());
	}

	/** As it hangs at this door, or null if there is none to hang at. */
	private static @Nullable BlockState hung(BlockState bar, BlockState door) {
		Direction toDoor = bar.getValue(FACING);
		if (!(door.getBlock() instanceof DoorBlock) || door.getValue(DoorBlock.FACING).getAxis() != toDoor.getAxis()) {
			return null;
		}
		// A shut door stands at the edge that it faces away from.
		return bar.setValue(DEEP, door.getValue(DoorBlock.FACING) != toDoor).setValue(LIFTED, door.getValue(DoorBlock.OPEN));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, DEEP, LIFTED);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		if (clicked.getAxis().isVertical()) {
			return null;
		}
		BlockState bar = defaultBlockState().setValue(FACING, clicked.getOpposite());
		return hung(bar, context.getLevel().getBlockState(context.getClickedPos().relative(clicked.getOpposite())));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return hung(state, level.getBlockState(pos.relative(state.getValue(FACING)))) != null;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
		if (side != state.getValue(FACING)) {
			return state;
		}
		BlockState hung = hung(state, neighbourState);
		return hung == null ? Blocks.AIR.defaultBlockState() : hung;
	}

	/** It hangs where the hand goes, so using it uses the door. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		BlockPos at = pos.relative(state.getValue(FACING));
		BlockState door = level.getBlockState(at);
		if (!(door.getBlock() instanceof DoorBlock block) || !block.type().canOpenByHand()) {
			return InteractionResult.PASS;
		}
		block.setOpen(player, level, door, at, !block.isOpen(door));
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Direction toDoor = state.getValue(FACING);
		if (state.getValue(LIFTED)) {
			return switch (toDoor) {
				case SOUTH -> Block.box(12, 0, 13, 16, 16, 16);
				case EAST -> Block.box(13, 0, 0, 16, 16, 4);
				case WEST -> Block.box(0, 0, 12, 3, 16, 16);
				default -> Block.box(0, 0, 0, 4, 16, 3);
			};
		}
		int in = state.getValue(DEEP) ? REACH : 0;
		return switch (toDoor) {
			case SOUTH -> Block.box(0, 4, 13 + in, 16, 10, 16 + in);
			case EAST -> Block.box(13 + in, 4, 0, 16 + in, 10, 16);
			case WEST -> Block.box(-in, 4, 0, 3 - in, 10, 16);
			default -> Block.box(0, 4, -in, 16, 10, 3 - in);
		};
	}
}
