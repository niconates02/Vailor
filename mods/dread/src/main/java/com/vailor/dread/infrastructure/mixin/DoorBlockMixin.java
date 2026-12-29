package com.vailor.dread.infrastructure.mixin;

import com.vailor.dread.infrastructure.guard.DoorBarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The three ways a door opens: a player's hand, a creature or a gust, and redstone. */
@Mixin(DoorBlock.class)
abstract class DoorBlockMixin {
	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$holdAgainstHands(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> info) {
		if (((DoorBlock) (Object) this).type().canOpenByHand() && DoorBarBlock.holds(level, pos, state, player)) {
			DoorBarBlock.rattle(player, level, pos);
			info.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "setOpen", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$holdAgainstCreatures(@Nullable Entity opener, Level level, BlockState state, BlockPos pos, boolean shouldOpen,
			CallbackInfo info) {
		if (shouldOpen && state.getBlock() instanceof DoorBlock && DoorBarBlock.holds(level, pos, state, opener)) {
			info.cancel();
		}
	}

	@Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$holdAgainstRedstone(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
			boolean movedByPiston, CallbackInfo info) {
		if (DoorBarBlock.holds(level, pos, state, null)) {
			info.cancel();
		}
	}
}
