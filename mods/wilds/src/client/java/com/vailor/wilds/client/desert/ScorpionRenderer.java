package com.vailor.wilds.client.desert;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.desert.Scorpion;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

/** Scorpions shine blue-green under the moon. Drawn a second time only while they do. */
final class ScorpionRenderer extends DesertRenderer<Scorpion> {
	private static final float FADES_OVER = 1 / 0.6F;

	ScorpionRenderer(Parts parts) {
		super(parts);
		addLayer(new Glow(this));
	}

	@Override
	public void extractRenderState(Scorpion animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		boolean moonlit = animal.level().isDarkOutside() && animal.level().canSeeSky(animal.blockPosition())
				&& !animal.level().isRaining();
		((DesertRenderState) state).glow = moonlit ? Math.max(0, 1 - animal.rest(partialTicks) * FADES_OVER) : 0;
	}

	private static final class Glow extends RenderLayer<AnimalRenderState, AnimalModel> {
		private static final RenderType LIGHT = RenderTypes.eyes(AnimalType.id("textures/entity/scorpion_glow.png"));

		private Glow(RenderLayerParent<AnimalRenderState, AnimalModel> renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
			if (state instanceof DesertRenderState small && small.glow > 0 && !state.isInvisible) {
				collector.order(1).submitModel(getParentModel(), state, pose, LIGHT, light, OverlayTexture.NO_OVERLAY,
						ARGB.colorFromFloat(1, small.glow, small.glow, small.glow), null, state.outlineColor);
			}
		}
	}
}
