package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.iceologer.IceFall.Stage;
import com.vailor.encore.infrastructure.iceologer.ConjuredIce;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

/** The game's own shadows fade with height, so this one draws its own: it is the warning, and must be plain to see. */
final class ConjuredIceRenderer extends EntityRenderer<ConjuredIce, ConjuredIceRenderState> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/conjured_ice.png");
	private static final Identifier SHADOW = EncoreMod.id("textures/entity/conjured_ice_shadow.png");
	private static final float OFF_THE_GROUND = 0.03F;
	private static final double SHADOW_REACHES = 16;

	private final ConjuredIceModel ice;
	private final ConjuredIceModel shadow;

	ConjuredIceRenderer(EntityRendererProvider.Context context) {
		super(context);
		ice = new ConjuredIceModel(context.bakeLayer(ConjuredIceModel.LAYER));
		shadow = new ConjuredIceModel(context.bakeLayer(ConjuredIceModel.SHADOW_LAYER));
	}

	@Override
	public ConjuredIceRenderState createRenderState() {
		return new ConjuredIceRenderState();
	}

	@Override
	public void extractRenderState(ConjuredIce entity, ConjuredIceRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		// The ground is known for where it is now, and it is drawn a little behind that.
		state.shadowBelow = (float) (entity.shadowBelow() + state.y - entity.getY());
		state.shadow = entity.shadow(partialTicks);
		state.shakes = entity.stage() == Stage.LOCKS || entity.stage() == Stage.FALLS;
	}

	@Override
	public void submit(ConjuredIceRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501F, 0);
		collector.submitModel(ice, state, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();

		if (state.shadow > 0 && state.shadowBelow < SHADOW_REACHES) {
			// A state of its own, so that it does not shake along with the ice.
			ConjuredIceRenderState still = new ConjuredIceRenderState();
			pose.pushPose();
			pose.translate(0, OFF_THE_GROUND - state.shadowBelow, 0);
			pose.scale(-1, -1, 1);
			pose.translate(0, -1.5F, 0);
			collector.submitModel(shadow, still, pose, RenderTypes.entityTranslucent(SHADOW), state.lightCoords, OverlayTexture.NO_OVERLAY,
					ARGB.colorFromFloat(state.shadow, 1, 1, 1), null, 0);
			pose.popPose();
		}
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(ConjuredIce entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).expandTowards(0, -SHADOW_REACHES, 0);
	}
}
