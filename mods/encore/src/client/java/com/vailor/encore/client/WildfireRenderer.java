package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.wildfire.Wildfire;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class WildfireRenderer extends MobRenderer<Wildfire, WildfireRenderState, WildfireModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/wildfire.png");
	private static final Identifier GLOW = EncoreMod.id("textures/entity/wildfire_glow.png");
	private static final int BRIGHT = 15;
	private static final double SHIELDS_REACH = 1;

	WildfireRenderer(EntityRendererProvider.Context context) {
		super(context, new WildfireModel(context.bakeLayer(WildfireModel.LAYER)), 0.9F);
		addLayer(new Glow(this));
	}

	@Override
	protected int getBlockLightLevel(Wildfire wildfire, BlockPos pos) {
		return BRIGHT;
	}

	@Override
	public WildfireRenderState createRenderState() {
		return new WildfireRenderState();
	}

	@Override
	public void extractRenderState(Wildfire wildfire, WildfireRenderState state, float partialTicks) {
		super.extractRenderState(wildfire, state, partialTicks);
		state.shields = wildfire.shields();
		state.raised = wildfire.raised(partialTicks);
		state.opened = wildfire.opened(partialTicks);
		state.slumped = wildfire.slumped(partialTicks);
	}

	@Override
	protected AABB getBoundingBoxForCulling(Wildfire wildfire, float partialTicks) {
		return super.getBoundingBoxForCulling(wildfire, partialTicks).inflate(SHIELDS_REACH, 0, SHIELDS_REACH);
	}

	@Override
	public Identifier getTextureLocation(WildfireRenderState state) {
		return TEXTURE;
	}

	/** All but the helmet, without any shading: fire has no dark side. */
	private static final class Glow extends RenderLayer<WildfireRenderState, WildfireModel> {
		Glow(WildfireRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, WildfireRenderState state, float yRot, float xRot) {
			if (!state.isInvisible) {
				collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentEmissive(GLOW), light, getOverlayCoords(state, 0), state.outlineColor);
			}
		}
	}
}
