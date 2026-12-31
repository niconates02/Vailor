package com.vailor.stonewake.client;

import java.util.function.Function;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Light without any shade, as the eyes of an enderman are drawn, but a hair nearer to the camera: on parts without thickness, such as
 * crystals, it would else flicker through the skin. The game's other glow for creatures still darkens the sides of a body, its front too.
 */
final class Shine {
	private static final Function<Identifier, RenderType> TYPES = Util.memoize(texture -> RenderType.create("vailor_stonewake_shine",
			RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.EYES, stage)))
					.withTexture("Sampler0", texture).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).sortOnUpload().createRenderSetup()));

	private Shine() {
	}

	static RenderType of(Identifier texture) {
		return TYPES.apply(texture);
	}
}
