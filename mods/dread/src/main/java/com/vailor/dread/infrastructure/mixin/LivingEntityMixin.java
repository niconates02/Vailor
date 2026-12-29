package com.vailor.dread.infrastructure.mixin;

import com.vailor.dread.infrastructure.trophy.HushedBoots;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Landing, for the ear. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "playBlockFallSound", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$landSoftly(CallbackInfo info) {
		if (HushedBoots.wornBy((LivingEntity) (Object) this)) {
			info.cancel();
		}
	}
}
