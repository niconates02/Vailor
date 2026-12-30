package com.vailor.refrain.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What the game calls somebody without a name of their own. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "getTypeName", at = @At("RETURN"))
	private Component vailor_refrain$byColor(Component name) {
		Color color = Colors.of((Entity) (Object) this);
		return color == null ? name : Colors.name(color);
	}
}
