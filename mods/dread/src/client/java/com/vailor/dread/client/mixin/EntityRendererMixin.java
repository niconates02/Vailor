package com.vailor.dread.client.mixin;

import com.vailor.dread.client.LensSight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only for whoever holds the lens: a real glow would show to everyone. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void vailor_dread$glowInTheLens(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo info) {
		if (state.outlineColor == 0 && LensSight.shows(entity)) {
			state.outlineColor = LensSight.GLOW;
		}
	}
}
