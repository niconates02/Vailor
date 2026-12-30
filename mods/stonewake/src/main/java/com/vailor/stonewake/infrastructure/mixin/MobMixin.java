package com.vailor.stonewake.infrastructure.mixin;

import com.vailor.stonewake.infrastructure.base.Peace;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pets, villagers and other golems are at peace with ours. */
@Mixin(Mob.class)
abstract class MobMixin {
	@Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
	private void vailor_stonewake$keepPeace(LivingEntity target, CallbackInfoReturnable<Boolean> info) {
		if (Peace.leavesAlone((Mob) (Object) this, target)) {
			info.setReturnValue(false);
		}
	}
}
