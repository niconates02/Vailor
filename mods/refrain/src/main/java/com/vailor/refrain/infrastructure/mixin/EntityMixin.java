package com.vailor.refrain.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Watchers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the game calls somebody without a name of their own, and that a gray one is in nobody's way. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "getTypeName", at = @At("RETURN"))
	private Component vailor_refrain$byColor(Component name) {
		Color color = Colors.of((Entity) (Object) this);
		return color == null ? name : Colors.name(color);
	}

	/** They pass through each other: whoever is watched goes on as if nobody were there. */
	@Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
	private void vailor_refrain$letsPass(Entity other, CallbackInfo info) {
		Entity self = (Entity) (Object) this;
		if (self instanceof Allay && Watchers.isBetween(self, other) || other instanceof Allay && Watchers.isBetween(other, self)) {
			info.cancel();
		}
	}
}
