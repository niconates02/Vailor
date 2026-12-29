package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Latchwight;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class LatchwightRenderer extends MobRenderer<Latchwight, LatchwightRenderState, LatchwightModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/latchwight.png");

	LatchwightRenderer(EntityRendererProvider.Context context) {
		super(context, new LatchwightModel(context.bakeLayer(LatchwightModel.LAYER)), 0.5F);
	}

	@Override
	public LatchwightRenderState createRenderState() {
		return new LatchwightRenderState();
	}

	@Override
	public void extractRenderState(Latchwight entity, LatchwightRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.bend = entity.bend(partialTicks);
		state.agape = entity.agape(partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
	}

	/** Its arms reach well beyond the box that fits a doorway. */
	@Override
	protected AABB getBoundingBoxForCulling(Latchwight entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(1);
	}

	@Override
	public Identifier getTextureLocation(LatchwightRenderState state) {
		return TEXTURE;
	}
}
