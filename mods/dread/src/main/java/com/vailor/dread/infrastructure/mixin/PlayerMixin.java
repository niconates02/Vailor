package com.vailor.dread.infrastructure.mixin;

import com.vailor.dread.infrastructure.trophy.HushedBoots;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Footsteps, for the ear. */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$stepSoftly(BlockPos pos, BlockState state, CallbackInfo info) {
		if (HushedBoots.wornBy((Player) (Object) this)) {
			info.cancel();
		}
	}
}
