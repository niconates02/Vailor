package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.termite.Termite;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

final class TermiteRenderer extends AgeableMobRenderer<Termite, TermiteRenderState, TermiteModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/termite.png");

	TermiteRenderer(EntityRendererProvider.Context context) {
		super(context, new TermiteModel(context.bakeLayer(TermiteModel.LAYER)), new TermiteModel(context.bakeLayer(TermiteModel.YOUNG_LAYER)), 0.18F);
	}

	@Override
	public TermiteRenderState createRenderState() {
		return new TermiteRenderState();
	}

	@Override
	public void extractRenderState(Termite termite, TermiteRenderState state, float partialTicks) {
		super.extractRenderState(termite, state, partialTicks);
		state.carries = termite.carries();
	}

	@Override
	public Identifier getTextureLocation(TermiteRenderState state) {
		return TEXTURE;
	}
}
