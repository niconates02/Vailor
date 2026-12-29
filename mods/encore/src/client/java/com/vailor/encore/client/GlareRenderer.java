package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.glare.Glare;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

final class GlareRenderer extends AgeableMobRenderer<Glare, GlareRenderState, GlareModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/glare.png");

	private final ItemModelResolver items;

	GlareRenderer(EntityRendererProvider.Context context) {
		super(context, new GlareModel(context.bakeLayer(GlareModel.LAYER)), new GlareModel(context.bakeLayer(GlareModel.YOUNG_LAYER)), 0.35F);
		items = context.getItemModelResolver();
		addLayer(new CarriedTorch(this));
	}

	@Override
	public GlareRenderState createRenderState() {
		return new GlareRenderState();
	}

	@Override
	public void extractRenderState(Glare glare, GlareRenderState state, float partialTicks) {
		super.extractRenderState(glare, state, partialTicks);
		state.sulk = glare.sulk(partialTicks);
		items.updateForLiving(state.torch, glare.getMainHandItem(), ItemDisplayContext.GROUND, glare);
	}

	@Override
	public Identifier getTextureLocation(GlareRenderState state) {
		return TEXTURE;
	}

	private static final class CarriedTorch extends RenderLayer<GlareRenderState, GlareModel> {
		CarriedTorch(GlareRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, GlareRenderState state, float yRot, float xRot) {
			if (state.torch.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toRoots(pose);
			state.torch.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
