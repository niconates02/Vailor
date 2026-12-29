package com.vailor.dread.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.vailor.dread.infrastructure.trophy.HushedBoots;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swimming and splashing, for the ear. The spray stays. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "playSwimSound", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$swimSoftly(float volume, CallbackInfo info) {
		if (HushedBoots.wornBy((Entity) (Object) this)) {
			info.cancel();
		}
	}

	@WrapWithCondition(method = "doWaterSplashEffect",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private boolean vailor_dread$splashSoftly(Entity splashing, SoundEvent sound, float volume, float pitch) {
		return !HushedBoots.wornBy(splashing);
	}
}
