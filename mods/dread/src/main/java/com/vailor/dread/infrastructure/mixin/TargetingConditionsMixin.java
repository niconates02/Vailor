package com.vailor.dread.infrastructure.mixin;

import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creatures ask this before they flee from someone or go for them. Following food is the other kind
 * of question, and a cloak has no part in it.
 */
@Mixin(TargetingConditions.class)
abstract class TargetingConditionsMixin {
	@Shadow
	@Final
	private boolean isCombat;
	@Shadow
	private double range;

	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$overlookCloak(ServerLevel level, @Nullable LivingEntity targeter, LivingEntity target,
			CallbackInfoReturnable<Boolean> info) {
		if (isCombat && range > 0 && targeter != null && BorrowedCloak.hidesFrom(targeter, target, range)) {
			info.setReturnValue(false);
		}
	}
}
