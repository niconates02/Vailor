package com.vailor.machina.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.vailor.machina.client.PlatedLook;
import com.vailor.machina.infrastructure.metal.Coats;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives plated gear its rim, wherever an item is drawn. */
@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
	@Inject(method = "appendItemLayers", at = @At("HEAD"))
	private void vailor_machina$before(CallbackInfo info, @Local(argsOnly = true) ItemStackRenderState output, @Share("first") LocalIntRef first) {
		first.set(((ItemStackRenderStateAccessor) output).vailor_machina$count());
	}

	@Inject(method = "appendItemLayers", at = @At("TAIL"))
	private void vailor_machina$plate(CallbackInfo info, @Local(argsOnly = true) ItemStackRenderState output, @Local(argsOnly = true) ItemStack item,
			@Share("first") LocalIntRef first) {
		int from = first.get();
		Coats.on(item).ifPresent(plating -> PlatedLook.plate(output, from, plating));
	}
}
