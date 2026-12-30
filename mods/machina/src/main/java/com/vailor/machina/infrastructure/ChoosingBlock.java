package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A tall machine that can make several things of the same item. Sneaking with an empty hand goes on to the next. */
public abstract class ChoosingBlock extends TallHandWorkedBlock {
	protected ChoosingBlock(BlockBehaviour.Properties properties, BlockEntityType.BlockEntitySupplier<? extends ChoosingBlockEntity> factory) {
		super(properties, factory);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (!level.isClientSide() && level.getBlockEntity(TwoHigh.foot(state, pos)) instanceof ChoosingBlockEntity machine) {
			player.sendOverlayMessage(machine.chooseNext(player));
			level.playSound(null, pos, SoundEvents.UI_STONECUTTER_SELECT_RECIPE, SoundSource.BLOCKS, 0.8F, 1);
		}
		return InteractionResult.SUCCESS;
	}
}
