package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.Keeping;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.birds.CageBird;
import com.vailor.wilds.infrastructure.pets.birds.CageBirds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stands or hangs, with a perch for two small birds. A click opens and shuts it; with a bird on the shoulder it
 * goes in first. Crouch to take one out onto the shoulder.
 */
public final class BirdCageBlock extends PetHouseBlock {
	public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
	private static final VoxelShape STANDING_SHAPE = Block.column(12, 0, 15);
	private static final VoxelShape HANGING_SHAPE = Block.column(12, 0, 16);
	private static final double PERCH = 4 / 16.0;
	private static final VoxelShape FLOOR = Block.column(12, 3, 4);
	/** Blocks from the middle of the perch when there are two. */
	private static final double ASIDE = 0.18;
	/** The perch is a little nearer the door, for the tails. */
	private static final double FORWARD = 0.09;

	public BirdCageBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HANGING, false));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		for (Direction look : context.getNearestLookingDirections()) {
			if (look.getAxis() == Direction.Axis.Y) {
				BlockState there = state.setValue(HANGING, look == Direction.UP);
				if (there.canSurvive(context.getLevel(), context.getClickedPos())) {
					return there;
				}
			}
		}
		return null;
	}

	private static Direction support(BlockState state) {
		return state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction support = support(state);
		return Block.canSupportCenter(level, pos.relative(support), support.getOpposite());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighbour, BlockState beside, RandomSource random) {
		return side == support(state) && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, side, neighbour, beside, random);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer owner) {
			if (player.isSecondaryUseActive() && takeOut(level, pos, owner)) {
				return InteractionResult.SUCCESS;
			}
			if (Shoulders.carries(owner, CageBirds::isOne)) {
				return putIn(state, level, pos, owner);
			}
		}
		return super.useWithoutItem(state, level, pos, player, hit);
	}

	private InteractionResult putIn(BlockState state, Level level, BlockPos pos, ServerPlayer owner) {
		if (!Keeping.hasRoom(level, pos, this)) {
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.cage_full"));
			return InteractionResult.SUCCESS;
		}
		Shoulders.takeDown(owner, CageBirds::isOne, place(state, pos, 0, 1)).ifPresent(bird -> {
			bird.setRidesShoulder(false);
			bird.keeping().settleIn(pos);
			swing(level, pos, state, owner, false);
		});
		return InteractionResult.SUCCESS;
	}

	/** Whether there was one of theirs. */
	private static boolean takeOut(Level level, BlockPos pos, ServerPlayer owner) {
		for (WildAnimal pet : own(level, pos, owner)) {
			if (pet instanceof CageBird bird) {
				bird.rideOutWith(owner, pos);
				return true;
			}
		}
		return false;
	}

	@Override
	public int room() {
		return 2;
	}

	@Override
	public Vec3 place(BlockState state, BlockPos pos, int index, int of) {
		Direction front = state.getValue(FACING);
		double aside = of < 2 ? 0 : index == 0 ? -ASIDE : ASIDE;
		return Vec3.atBottomCenterOf(pos).add(front.getUnitVec3().scale(FORWARD)).add(front.getClockWise().getUnitVec3().scale(aside)).add(0, PERCH, 0);
	}

	@Override
	VoxelShape floor(BlockState state) {
		return FLOOR;
	}

	@Override
	boolean isOpenBelow() {
		return true;
	}

	@Override
	SoundEvent creak(boolean open) {
		return open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HANGING) ? HANGING_SHAPE : STANDING_SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HANGING);
	}
}
