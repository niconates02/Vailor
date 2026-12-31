package com.vailor.refrain.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.refrain.domain.Color;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

/**
 * The light of an allay in its own color. The game only draws its blue one as if it stood in full light, which leaves softer colors dull.
 * A gray one is without it until it is cheered.
 */
final class Glow extends RenderLayer<AllayRenderState, AllayModel> {
	Glow(RenderLayerParent<AllayRenderState, AllayModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AllayRenderState state, float yRot, float xRot) {
		Color color = state.getData(Looks.COLOR);
		if (color == null || state.isInvisible) {
			return;
		}
		Float cheer = state.getData(Looks.CHEER);
		float strength = cheer == null ? 1 : Math.clamp(cheer, 0F, 1F);
		if (strength > 0.01F) {
			collector.order(1).submitModel(getParentModel(), state, pose, Shine.of(Looks.glow(color)), light, OverlayTexture.NO_OVERLAY,
					ARGB.white(strength), null, state.outlineColor);
		}
	}
}
