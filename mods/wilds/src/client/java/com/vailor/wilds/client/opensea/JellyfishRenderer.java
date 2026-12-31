package com.vailor.wilds.client.opensea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.ocean.OpenSeaRenderState;
import com.vailor.wilds.domain.opensea.Drift;
import com.vailor.wilds.domain.opensea.NightGlow;
import com.vailor.wilds.infrastructure.opensea.Jellyfish;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.jspecify.annotations.Nullable;

/** Clear at the rim, and with a soft light of its own once it gets dark. Out of the water it is a flat heap. */
final class JellyfishRenderer extends OpenSeaRenderer<Jellyfish> {
	private static final float FLAT = 0.45F;
	private static final int LIGHTS_ITSELF = 8;

	JellyfishRenderer(Parts parts) {
		super(parts);
		addLayer(new Glow(this, parts.looks()));
	}

	@Override
	public void extractRenderState(Jellyfish jelly, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(jelly, state, partialTicks);
		OpenSeaRenderState sea = (OpenSeaRenderState) state;
		// The model beats by these two. Taken from the world's clock, the bell closes just when the animal rises.
		sea.phase = 0;
		sea.ageInTicks = (float) (jelly.beat(partialTicks) / Drift.BEAT_SPEED);
		sea.stranded = !jelly.isInWater() && jelly.onGround();
		sea.squeeze = sea.stranded ? 0 : -1;
		if (sea.stranded) {
			sea.ageInTicks = 0;
		}
		sea.glow = NightGlow.at(jelly.level().environmentAttributes().getDimensionValue(EnvironmentAttributes.SKY_LIGHT_LEVEL));
		// Its own light falls on its arms, or they would hang from it like black threads.
		sea.lightCoords = LightCoordsUtil.max(sea.lightCoords, LightCoordsUtil.pack(Math.round(LIGHTS_ITSELF * sea.glow), 0));
	}

	@Override
	protected void setupRotations(AnimalRenderState state, PoseStack pose, float bodyRot, float scale) {
		super.setupRotations(state, pose, bodyRot, scale);
		if (state instanceof OpenSeaRenderState sea && sea.stranded) {
			pose.scale(1.15F, FLAT, 1.15F);
		}
	}

	@Override
	protected @Nullable RenderType getRenderType(AnimalRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
		return isBodyVisible && !forceTransparent ? RenderTypes.entityTranslucent(getTextureLocation(state))
				: super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
	}

	private static final class Glow extends RenderLayer<AnimalRenderState, AnimalModel> {
		private final List<RenderType> lights;

		private Glow(RenderLayerParent<AnimalRenderState, AnimalModel> renderer, Looks looks) {
			super(renderer);
			lights = looks.adults().stream().map(Glow::light).toList();
		}

		private static RenderType light(Identifier coat) {
			return RenderTypes.eyes(coat.withPath(path -> path.replace(".png", "_glow.png")));
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
			if (state.isInvisible || !(state instanceof OpenSeaRenderState sea) || sea.glow <= 0 || sea.stranded) {
				return;
			}
			int strength = ARGB.white(sea.glow * (0.85F + 0.15F * Mth.sin(state.ageInTicks * (float) Drift.BEAT_SPEED)));
			collector.order(1).submitModel(getParentModel(), state, pose, lights.get(Math.clamp(state.variant, 0, lights.size() - 1)), light,
					OverlayTexture.NO_OVERLAY, strength, null, state.outlineColor);
		}
	}
}
