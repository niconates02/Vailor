package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.mossy.MossyGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class MossyGolemRenderer extends GolemRenderer<MossyGolem, GolemRenderState, MossyGolemModel> {
	private static final float REACHES = 12;

	private final Easing resting = new Easing();
	private final Easing healing = new Easing();

	MossyGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new MossyGolemModel(context.bakeLayer(MossyGolemModel.LAYER)), 0.55F, "mossy_golem");
	}

	@Override
	public GolemRenderState createRenderState() {
		return new GolemRenderState();
	}

	@Override
	public void extractRenderState(MossyGolem golem, GolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.resting = resting.towards(golem, golem.isResting(), SETTLES, state.ageInTicks);
		state.working = healing.towards(golem, golem.isHealing(), REACHES, state.ageInTicks);
	}
}
