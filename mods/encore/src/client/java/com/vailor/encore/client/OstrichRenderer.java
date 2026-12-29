package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class OstrichRenderer extends AgeableMobRenderer<Ostrich, OstrichRenderState, OstrichModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/ostrich.png");
	/** How far its neck and tail reach out of the space it takes up. */
	private static final double REACH = 0.9;

	OstrichRenderer(EntityRendererProvider.Context context) {
		super(context, new OstrichModel(context.bakeLayer(OstrichModel.LAYER)), new OstrichModel(context.bakeLayer(OstrichModel.YOUNG_LAYER)), 0.6F);
	}

	@Override
	public OstrichRenderState createRenderState() {
		return new OstrichRenderState();
	}

	@Override
	public void extractRenderState(Ostrich ostrich, OstrichRenderState state, float partialTicks) {
		super.extractRenderState(ostrich, state, partialTicks);
		state.saddled = ostrich.isSaddled();
		state.ruffled = ostrich.ruffled(partialTicks);
		state.headDown = ostrich.headDown(partialTicks);
		state.sitting = ostrich.sitting(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(OstrichRenderState state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Ostrich ostrich, float partialTicks) {
		return super.getBoundingBoxForCulling(ostrich, partialTicks).inflate(REACH, 0, REACH);
	}
}
