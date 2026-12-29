package com.vailor.wilds.client;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.infrastructure.Thrumhorn;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class ThrumhornRenderer extends AgeableMobRenderer<Thrumhorn, ThrumhornRenderState, ThrumhornModel> {
	private static final Identifier TEXTURE =
			Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, "textures/entity/thrumhorn.png");

	public ThrumhornRenderer(EntityRendererProvider.Context context) {
		super(context, new ThrumhornModel(context.bakeLayer(ThrumhornModel.ADULT)),
				new ThrumhornModel(context.bakeLayer(ThrumhornModel.BABY)), 0.7F);
	}

	@Override
	public Identifier getTextureLocation(ThrumhornRenderState state) {
		return TEXTURE;
	}

	@Override
	public ThrumhornRenderState createRenderState() {
		return new ThrumhornRenderState();
	}

	@Override
	public void extractRenderState(Thrumhorn entity, ThrumhornRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.mood = entity.mood();
		state.headDown = entity.headDown(partialTicks);
	}
}
