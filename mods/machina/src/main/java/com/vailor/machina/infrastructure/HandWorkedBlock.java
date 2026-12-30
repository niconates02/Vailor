package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Use it with something it works on to fill it, and with an empty hand to take what it made. */
public abstract class HandWorkedBlock extends MachineBlock {
	protected HandWorkedBlock(BlockBehaviour.Properties properties,
			BlockEntityType.BlockEntitySupplier<? extends HandWorkedBlockEntity> factory) {
		super(properties, factory);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		return fill(stack, level, pos, player);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return empty(level, pos, player);
	}

	static InteractionResult fill(ItemStack stack, Level level, BlockPos pos, Player player) {
		if (!(level.getBlockEntity(pos) instanceof HandWorkedBlockEntity machine)
				|| !machine.canPlaceItem(WorkingBlockEntity.INPUT, stack)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide() && machine.fill(player, stack)) {
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
		}
		return InteractionResult.SUCCESS;
	}

	static InteractionResult empty(Level level, BlockPos pos, Player player) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof HandWorkedBlockEntity machine) {
			// Asked first: what it says is about what was in it.
			player.sendOverlayMessage(machine.report());
			machine.empty(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return null;
	}
}
