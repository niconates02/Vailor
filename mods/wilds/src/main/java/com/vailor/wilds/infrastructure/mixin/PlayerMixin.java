package com.vailor.wilds.infrastructure.mixin;

import com.vailor.wilds.infrastructure.kit.Jaws;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sneaking climbs off a mount, but not out of an animal's jaws. Fabric has no event for it. */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void vailor_wilds$heldInJaws(CallbackInfoReturnable<Boolean> result) {
		if (Jaws.holderOf((Player) (Object) this) != null) {
			result.setReturnValue(false);
		}
	}
}
