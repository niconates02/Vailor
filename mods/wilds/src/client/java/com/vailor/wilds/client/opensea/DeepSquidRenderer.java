package com.vailor.wilds.client.opensea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.ocean.OpenSeaRenderState;
import com.vailor.wilds.infrastructure.opensea.DeepSquid;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Lays a great squid flat to swim, turns its arms towards whoever it holds or warns, and lights its eyes if they have a light. */
final class DeepSquidRenderer<T extends DeepSquid> extends OpenSeaRenderer<T> {
	private static final float LYING = 1.45F;
	private static final float EYES_AT_REST = 0.3F;

	private DeepSquidRenderer(Parts parts) {
		super(parts);
	}

	static <T extends DeepSquid> DeepSquidRenderer<T> plain(Parts parts) {
		return new DeepSquidRenderer<>(parts);
	}

	static <T extends DeepSquid> DeepSquidRenderer<T> withEyeLight(Parts parts) {
		DeepSquidRenderer<T> renderer = new DeepSquidRenderer<>(parts);
		renderer.addLayer(new EyeLight(renderer, parts.looks().adults().getFirst()));
		return renderer;
	}

	@Override
	public void extractRenderState(T squid, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(squid, state, partialTicks);
		OpenSeaRenderState sea = (OpenSeaRenderState) state;
		sea.tilt = Mth.lerp(squid.armsFirst(partialTicks), LYING, -LYING);
		sea.stroke = squid.armsOpen(partialTicks);
		sea.warning = squid.shown(Act.WARNING, partialTicks);
		sea.reaching = squid.shown(Act.REACHING, partialTicks);
		sea.wrapping = squid.shown(Act.WRAPPING, partialTicks);
		sea.glow = Mth.lerp(Math.max(sea.warning, Math.max(sea.reaching, sea.wrapping)), EYES_AT_REST, 1);
	}

	/** The tentacles reach three times as far as the body is wide. */
	@Override
	protected AABB getBoundingBoxForCulling(T squid, float partialTicks) {
		return super.getBoundingBoxForCulling(squid, partialTicks).inflate(squid.getBbWidth());
	}

	private static final class EyeLight extends RenderLayer<AnimalRenderState, AnimalModel> {
		private final RenderType light;

		private EyeLight(RenderLayerParent<AnimalRenderState, AnimalModel> renderer, Identifier coat) {
			super(renderer);
			light = RenderTypes.eyes(coat.withPath(path -> path.replace(".png", "_glow.png")));
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int lightCoords, AnimalRenderState state, float yRot, float xRot) {
			if (!state.isInvisible && state instanceof OpenSeaRenderState sea) {
				collector.order(1).submitModel(getParentModel(), state, pose, light, lightCoords, OverlayTexture.NO_OVERLAY, ARGB.white(sea.glow), null, state.outlineColor);
			}
		}
	}
}
