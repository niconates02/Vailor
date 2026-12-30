package com.vailor.refrain.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vailor.refrain.client.Looks;
import com.vailor.refrain.domain.Cheer;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import net.minecraft.client.renderer.entity.AllayRenderer;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the picture changes. Without a color, or if another mod draws allays its own way, all is as it was. */
@Mixin(AllayRenderer.class)
abstract class AllayRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/allay/Allay;Lnet/minecraft/client/renderer/entity/state/AllayRenderState;F)V",
			at = @At("TAIL"), require = 0)
	private void vailor_refrain$seeColor(Allay allay, AllayRenderState state, float partialTicks, CallbackInfo info) {
		// Also when there is none: the same state may have been another allay's before.
		Color color = Colors.of(allay);
		state.setData(Looks.COLOR, color);
		Cheer cheer = color == Color.GRAY ? allay.getAttached(Colors.CHEER) : null;
		state.setData(Looks.CHEER, color != Color.GRAY ? null : cheer == null ? 0F : (Float) cheer.at(allay.level().getGameTime() + (double) partialTicks));
	}

	@ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/AllayRenderState;)Lnet/minecraft/resources/Identifier;",
			at = @At("RETURN"), require = 0)
	private Identifier vailor_refrain$wearColor(Identifier texture, AllayRenderState state) {
		Color color = state.getData(Looks.COLOR);
		return color == null ? texture : Looks.texture(color, state.getData(Looks.CHEER));
	}
}
