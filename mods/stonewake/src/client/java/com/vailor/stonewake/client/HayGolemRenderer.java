package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.hay.HayGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class HayGolemRenderer extends GolemRenderer<HayGolem, GolemRenderState, HayGolemModel> {
	private static final float BENDS = 5;

	private final Easing resting = new Easing();
	private final Easing harvesting = new Easing();

	HayGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new HayGolemModel(context.bakeLayer(HayGolemModel.LAYER)), 0.45F, "hay_golem");
	}

	@Override
	public GolemRenderState createRenderState() {
		return new GolemRenderState();
	}

	@Override
	public void extractRenderState(HayGolem golem, GolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.resting = resting.towards(golem, golem.isResting(), SETTLES, state.ageInTicks);
		state.working = harvesting.towards(golem, golem.isHarvesting(), BENDS, state.ageInTicks);
		state.load = golem.load();
	}
}
