package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.meerkat.Meerkat;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class MeerkatRenderer extends AgeableMobRenderer<Meerkat, MeerkatRenderState, MeerkatModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/meerkat.png");
	private static final double UPRIGHT_ABOVE = 0.4;

	MeerkatRenderer(EntityRendererProvider.Context context) {
		super(context, new MeerkatModel(context.bakeLayer(MeerkatModel.LAYER)), new MeerkatModel(context.bakeLayer(MeerkatModel.YOUNG_LAYER)), 0.25F);
	}

	@Override
	public MeerkatRenderState createRenderState() {
		return new MeerkatRenderState();
	}

	@Override
	public void extractRenderState(Meerkat meerkat, MeerkatRenderState state, float partialTicks) {
		super.extractRenderState(meerkat, state, partialTicks);
		state.upright = meerkat.upright(partialTicks);
		state.underground = meerkat.underground(partialTicks);
	}

	@Override
	protected float getShadowRadius(MeerkatRenderState state) {
		return super.getShadowRadius(state) * (1 - state.underground);
	}

	@Override
	public Identifier getTextureLocation(MeerkatRenderState state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Meerkat meerkat, float partialTicks) {
		return super.getBoundingBoxForCulling(meerkat, partialTicks).expandTowards(0, UPRIGHT_ABOVE, 0);
	}
}
