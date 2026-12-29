package com.vailor.kingdom.infrastructure.style;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Daub with a timber across it, which goes right through the wall and so is seen from both sides.
 * Placed, the foot of the timber is on the side aimed at, and in the middle it stands upright. An axe turns it.
 */
public final class BracedDaubBlock extends Block {
	public enum Brace implements StringRepresentable {
		/** Up towards positive x or z. */
		RISING,
		FALLING,
		CROSS,
		UPRIGHT;

		Brace next() {
			return values()[(ordinal() + 1) % values().length];
		}

		Brace turnedRound() {
			return this == RISING ? FALLING : this == FALLING ? RISING : this;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The way the wall faces. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final EnumProperty<Brace> BRACE = EnumProperty.create("brace", Brace.class);

	public BracedDaubBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(BRACE, Brace.RISING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		Direction.Axis axis = clicked.getAxis().isHorizontal() ? clicked.getAxis() : context.getHorizontalDirection().getAxis();
		Direction.Axis along = axis == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		double foot = context.getClickLocation().get(along) - context.getClickedPos().get(along);
		return defaultBlockState().setValue(AXIS, axis).setValue(BRACE, foot < 1 / 3.0 ? Brace.RISING : foot > 2 / 3.0 ? Brace.FALLING : Brace.UPRIGHT);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!stack.is(ItemTags.AXES) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, state.setValue(BRACE, state.getValue(BRACE).next()), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 0.7F, 1.2F);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
			stack.hurtAndBreak(1, player, hand);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		boolean alongX = state.getValue(AXIS) == Direction.Axis.Z;
		Direction up = rotation.rotate(alongX ? Direction.EAST : Direction.SOUTH);
		BlockState turned = state.setValue(AXIS, up.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
		return up.getAxisDirection() == Direction.AxisDirection.POSITIVE ? turned : turned.setValue(BRACE, state.getValue(BRACE).turnedRound());
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		Direction up = state.getValue(AXIS) == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
		return mirror.mirror(up) == up ? state : state.setValue(BRACE, state.getValue(BRACE).turnedRound());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, BRACE);
	}
}
