package com.vailor.kingdom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Pose;

/** Those who fight carry the realm's banner on a pole on their back, so that everyone sees whose they are. */
final class BannerLayer extends RenderLayer<SettlerRenderState, SettlerModel> {
	private static final Set<String> CARRY_IT = Set.of("guard", "day_guard", "archer");
	private static final float SIZE = 0.55F;
	/** From the neck down the back, in blocks. */
	private static final float DOWN = 0.3F, BACK = 0.12F;

	BannerLayer(RenderLayerParent<SettlerRenderState, SettlerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SettlerRenderState state, float yRot, float xRot) {
		if (state.banner.isEmpty() || !CARRY_IT.contains(state.post) || state.hasPose(Pose.SLEEPING) || state.isLying()) {
			return;
		}
		poseStack.pushPose();
		getParentModel().root().translateAndRotate(poseStack);
		getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0, DOWN, BACK);
		poseStack.scale(SIZE, SIZE, SIZE);
		CustomHeadLayer.translateToHead(poseStack, CustomHeadLayer.Transforms.DEFAULT);
		state.banner.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
