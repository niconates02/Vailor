package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.vulture.Vulture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

final class VultureRenderer extends MobRenderer<Vulture, VultureRenderState, VultureModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/vulture.png");
	/** How far its wings reach out of the space it takes up. */
	private static final double WINGS = 1.4;

	VultureRenderer(EntityRendererProvider.Context context) {
		super(context, new VultureModel(context.bakeLayer(VultureModel.LAYER)), 0.45F);
	}

	@Override
	public VultureRenderState createRenderState() {
		return new VultureRenderState();
	}

	@Override
	public void extractRenderState(Vulture vulture, VultureRenderState state, float partialTicks) {
		super.extractRenderState(vulture, state, partialTicks);
		state.spread = vulture.spread(partialTicks);
		state.peck = Mth.sin(vulture.getSwingAnimation(partialTicks) * Mth.PI);
	}

	@Override
	public Identifier getTextureLocation(VultureRenderState state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Vulture vulture, float partialTicks) {
		return super.getBoundingBoxForCulling(vulture, partialTicks).inflate(WINGS, 0.3, WINGS);
	}
}
