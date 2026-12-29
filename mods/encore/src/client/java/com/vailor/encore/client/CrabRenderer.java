package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import com.vailor.encore.infrastructure.crab.Crab;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

final class CrabRenderer extends AgeableMobRenderer<Crab, CrabRenderState, CrabModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/crab.png");
	private static final float SMALL_CLAW = 0.55F;
	/** How far its claw reaches out of the space it takes up. */
	private static final double REACH = 0.5;

	CrabRenderer(EntityRendererProvider.Context context) {
		super(context, new CrabModel(context.bakeLayer(CrabModel.LAYER)), new CrabModel(context.bakeLayer(CrabModel.YOUNG_LAYER)), 0.35F);
	}

	@Override
	public CrabRenderState createRenderState() {
		return new CrabRenderState();
	}

	@Override
	public void extractRenderState(Crab crab, CrabRenderState state, float partialTicks) {
		super.extractRenderState(crab, state, partialTicks);
		state.claw = switch (crab.clawSize()) {
			case NONE -> 0;
			case SMALL -> SMALL_CLAW;
			case WHOLE -> 1;
		};
		state.buried = crab.taken(Stance.BURIED, partialTicks);
		state.waving = crab.taken(Stance.WAVING, partialTicks);
		state.pinch = Mth.sin(crab.getSwingAnimation(partialTicks) * Mth.PI);
	}

	@Override
	public Identifier getTextureLocation(CrabRenderState state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Crab crab, float partialTicks) {
		return super.getBoundingBoxForCulling(crab, partialTicks).inflate(REACH);
	}
}
