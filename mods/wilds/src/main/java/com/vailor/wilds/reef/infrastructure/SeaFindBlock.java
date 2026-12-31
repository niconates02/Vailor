package com.vailor.wilds.reef.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** A find that an empty hand picks up as it is. */
abstract class SeaFindBlock extends SeafloorBlock {
	SeaFindBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty() || !player.mayBuild()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (!level.isClientSide() && level.removeBlock(pos, false)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(this));
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3F, 1.2F);
			level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(player, state));
		}
		return InteractionResult.SUCCESS;
	}
}
