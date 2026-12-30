package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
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

/** A {@link HandWorkedBlock} two blocks high, filled and emptied at either half. */
public abstract class TallHandWorkedBlock extends TallMachineBlock {
	protected TallHandWorkedBlock(BlockBehaviour.Properties properties,
			BlockEntityType.BlockEntitySupplier<? extends HandWorkedBlockEntity> factory) {
		super(properties, factory);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		return HandWorkedBlock.fill(stack, level, TwoHigh.foot(state, pos), player);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return HandWorkedBlock.empty(level, TwoHigh.foot(state, pos), player);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return null;
	}
}
