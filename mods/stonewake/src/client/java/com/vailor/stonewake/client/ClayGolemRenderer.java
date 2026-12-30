package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.clay.ClayGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class ClayGolemRenderer extends GolemRenderer<ClayGolem, GolemRenderState, ClayGolemModel> {
	private static final float SWING_TICKS = 10;

	private final Easing resting = new Easing();

	ClayGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new ClayGolemModel(context.bakeLayer(ClayGolemModel.LAYER)), 0.6F, "clay_golem");
	}

	@Override
	public GolemRenderState createRenderState() {
		return new GolemRenderState();
	}

	@Override
	public void extractRenderState(ClayGolem golem, GolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.resting = resting.towards(golem, golem.isResting(), SETTLES, state.ageInTicks);
		state.blow = golem.isSwinging() ? Math.clamp(1 - (golem.swingTicks() - partialTicks) / SWING_TICKS, 0, 1) : 0;
		state.load = golem.leads();
	}
}
