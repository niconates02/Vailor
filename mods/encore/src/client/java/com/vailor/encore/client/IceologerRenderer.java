package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.iceologer.Iceologer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

final class IceologerRenderer extends MobRenderer<Iceologer, IceologerRenderState, IceologerModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/iceologer.png");

	IceologerRenderer(EntityRendererProvider.Context context) {
		super(context, new IceologerModel(context.bakeLayer(IceologerModel.LAYER)), 0.5F);
	}

	@Override
	public IceologerRenderState createRenderState() {
		return new IceologerRenderState();
	}

	@Override
	public void extractRenderState(Iceologer iceologer, IceologerRenderState state, float partialTicks) {
		super.extractRenderState(iceologer, state, partialTicks);
		state.arms = iceologer.arms(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(IceologerRenderState state) {
		return TEXTURE;
	}
}
