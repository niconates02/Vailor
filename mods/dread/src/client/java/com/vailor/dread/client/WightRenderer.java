package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Wight;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Stands in until the wights have bodies of their own: a Latchwight as large as the wight is, also while it imitates somebody. */
final class WightRenderer extends MobRenderer<Wight, LatchwightRenderState, LatchwightModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/latchwight.png");
	private static final float LATCHWIGHT_HEIGHT = 2.7F;

	private final float scale;

	WightRenderer(EntityRendererProvider.Context context, float height) {
		super(context, new LatchwightModel(context.bakeLayer(LatchwightModel.LAYER)), 0.4F);
		scale = height / LATCHWIGHT_HEIGHT;
	}

	@Override
	public LatchwightRenderState createRenderState() {
		return new LatchwightRenderState();
	}

	@Override
	public void extractRenderState(Wight entity, LatchwightRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.agape = entity.hunt(partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
	}

	@Override
	protected void scale(LatchwightRenderState state, PoseStack poseStack) {
		poseStack.scale(scale, scale, scale);
	}

	/** Whoever it looks like, no name says so. */
	@Override
	protected boolean shouldShowName(Wight entity, double distanceToCameraSq) {
		return entity.guise().isNone() && super.shouldShowName(entity, distanceToCameraSq);
	}

	@Override
	public Identifier getTextureLocation(LatchwightRenderState state) {
		return TEXTURE;
	}
}
