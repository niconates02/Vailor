package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.client.Attire.Slot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** What is worn in one slot, in its own colour. */
final class RagLayer extends RenderLayer<WightRenderState, WightModel> {
	private final Slot slot;
	private final WightModel model;
	private final Identifier texture;

	RagLayer(RenderLayerParent<WightRenderState, WightModel> renderer, Slot slot, WightModel model, Identifier texture) {
		super(renderer);
		this.slot = slot;
		this.model = model;
		this.texture = texture;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, WightRenderState state, float yRot, float xRot) {
		if (state.attire.worn(slot) != Attire.NOTHING) {
			coloredCutoutModelCopyLayerRender(model, texture, poseStack, collector, lightCoords, state, state.attire.colour(slot), 1);
		}
	}
}
