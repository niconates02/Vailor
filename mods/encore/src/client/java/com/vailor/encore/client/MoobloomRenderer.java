package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

final class MoobloomRenderer extends AgeableMobRenderer<Moobloom, MoobloomRenderState, MoobloomModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/moobloom.png");

	MoobloomRenderer(EntityRendererProvider.Context context) {
		super(context, new MoobloomModel(context.bakeLayer(MoobloomModel.LAYER)), new MoobloomModel(context.bakeLayer(MoobloomModel.YOUNG_LAYER)), 0.7F);
		addLayer(new Pollen(this));
	}

	@Override
	public MoobloomRenderState createRenderState() {
		return new MoobloomRenderState();
	}

	@Override
	public void extractRenderState(Moobloom moobloom, MoobloomRenderState state, float partialTicks) {
		super.extractRenderState(moobloom, state, partialTicks);
		state.pollinated = moobloom.isPollinated();
	}

	@Override
	public Identifier getTextureLocation(MoobloomRenderState state) {
		return TEXTURE;
	}

	/** Pale dust on its flowers and back, a little brighter than the light around: golden milk is ready. */
	private static final class Pollen extends RenderLayer<MoobloomRenderState, MoobloomModel> {
		private static final Identifier DUST = EncoreMod.id("textures/entity/moobloom_pollen.png");
		private static final int GLOW = 8;

		Pollen(MoobloomRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, MoobloomRenderState state, float yRot, float xRot) {
			if (state.pollinated) {
				coloredCutoutModelCopyLayerRender(getParentModel(), DUST, pose, collector,
						LightCoordsUtil.lightCoordsWithEmission(light, GLOW), state, -1, 1);
			}
		}
	}
}
