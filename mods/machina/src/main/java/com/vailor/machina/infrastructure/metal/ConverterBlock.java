package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A vessel hung between two posts. The shaft through its sides tips it towards its front, where it pours. */
public final class ConverterBlock extends MachineBlock {
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

	public ConverterBlock(BlockBehaviour.Properties properties) {
		super(properties, ConverterBlockEntity::new);
	}

	/** Clients work the tilt out for themselves from the speed of the shaft. */
	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof ConverterBlockEntity converter) {
				converter.clientTick(tickLevel);
			}
		} : super.getTicker(level, state, type);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (!ConverterBlockEntity.isPigIron(stack) || !(level.getBlockEntity(pos) instanceof ConverterBlockEntity converter)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			int moved = converter.charge(stack);
			if (moved > 0) {
				stack.consume(moved, player);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.6F);
			}
			player.sendOverlayMessage(converter.report());
		}
		return InteractionResult.SUCCESS;
	}

	/** Tells how things stand. Sneaking takes a charge out again that was not blown yet. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ConverterBlockEntity converter) {
			if (player.isSecondaryUseActive()) {
				converter.takeBack(player);
			}
			player.sendOverlayMessage(converter.report());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return null;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** 0 empty, 1 to 6 pig iron, 10 steel, 15 soft iron. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof ConverterBlockEntity converter ? converter.signal() : 0;
	}
}
