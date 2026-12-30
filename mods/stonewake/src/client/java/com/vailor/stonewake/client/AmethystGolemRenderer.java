package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.core.BlockPos;

final class AmethystGolemRenderer extends GolemRenderer<AmethystGolem, CopperGolemRenderState, CopperGolemModel> {
	private static final String NAME = "amethyst_golem";
	private static final float TUNES_IN = 12;
	private static final int GLIMMER = 5;

	private final Easing resting = new Easing();
	private final Easing humming = new Easing();

	AmethystGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new AmethystGolemModel(context.bakeLayer(AmethystGolemModel.LAYER)), 0.5F, NAME);
		addLayer(new Glow<>(this, NAME));
	}

	@Override
	public CopperGolemRenderState createRenderState() {
		return new AmethystGolemRenderState();
	}

	@Override
	public void extractRenderState(AmethystGolem golem, CopperGolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		AmethystGolemRenderState amethyst = (AmethystGolemRenderState) state;
		amethyst.resting = resting.towards(golem, golem.isResting(), SETTLES, state.ageInTicks);
		amethyst.humming = humming.towards(golem, golem.isHumming(), TUNES_IN, state.ageInTicks);
	}

	/** As much light of its own as a cluster gives. */
	@Override
	protected int getBlockLightLevel(AmethystGolem golem, BlockPos pos) {
		return Math.max(GLIMMER, super.getBlockLightLevel(golem, pos));
	}
}
