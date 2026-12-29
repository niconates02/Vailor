package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Tarrier;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

final class TarrierRenderer extends MobRenderer<Tarrier, TarrierRenderState, TarrierModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/tarrier.png");
	private static final RenderType EYES = RenderTypes.eyes(DreadMod.id("textures/entity/tarrier_eyes.png"));

	TarrierRenderer(EntityRendererProvider.Context context) {
		super(context, new TarrierModel(context.bakeLayer(TarrierModel.LAYER)), 0.5F);
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return EYES;
			}
		});
	}

	@Override
	public TarrierRenderState createRenderState() {
		return new TarrierRenderState();
	}

	@Override
	public void extractRenderState(Tarrier entity, TarrierRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(TarrierRenderState state) {
		return TEXTURE;
	}
}
