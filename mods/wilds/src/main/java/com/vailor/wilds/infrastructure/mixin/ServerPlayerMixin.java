package com.vailor.wilds.infrastructure.mixin;

import com.vailor.wilds.infrastructure.pets.Shoulders;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets our shoulder pets hold on where the game would drop them. Fabric has no event for it. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@Inject(method = "removeEntitiesOnShoulder", at = @At("HEAD"), cancellable = true)
	private void vailor_wilds$holdOn(CallbackInfo info) {
		if (Shoulders.holdOn((ServerPlayer) (Object) this)) {
			info.cancel();
		}
	}
}
