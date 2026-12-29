package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.firefly.Fireflies;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

final class FirefliesRenderer extends MobRenderer<Fireflies, FirefliesRenderState, FirefliesModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/firefly.png");
	private static final int BRIGHT = 15;
	private static final int SEEDS = 1000;

	FirefliesRenderer(EntityRendererProvider.Context context) {
		super(context, new FirefliesModel(context.bakeLayer(FirefliesModel.LAYER)), 0);
	}

	@Override
	protected int getBlockLightLevel(Fireflies swarm, BlockPos pos) {
		return swarm.isLit() ? BRIGHT : super.getBlockLightLevel(swarm, pos);
	}

	@Override
	public FirefliesRenderState createRenderState() {
		return new FirefliesRenderState();
	}

	@Override
	public void extractRenderState(Fireflies swarm, FirefliesRenderState state, float partialTicks) {
		super.extractRenderState(swarm, state, partialTicks);
		state.lit = swarm.isLit();
		state.seed = swarm.getId() * 37 % SEEDS;
	}

	@Override
	public Identifier getTextureLocation(FirefliesRenderState state) {
		return TEXTURE;
	}
}
