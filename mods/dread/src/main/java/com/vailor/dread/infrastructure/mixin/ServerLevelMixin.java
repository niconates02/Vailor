package com.vailor.dread.infrastructure.mixin;

import com.vailor.dread.infrastructure.trophy.HushedBoots;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every sound that something can listen for passes through here. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@Inject(method = "gameEvent", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$hush(Holder<GameEvent> event, Vec3 position, GameEvent.Context context, CallbackInfo info) {
		if (HushedBoots.hush(event, context.sourceEntity())) {
			info.cancel();
		}
	}
}
