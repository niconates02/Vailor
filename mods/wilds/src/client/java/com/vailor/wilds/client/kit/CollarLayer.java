package com.vailor.wilds.client.kit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;

/** Draws the collar of a tame pet, if {@link Collars} knows where it goes. */
public final class CollarLayer extends RenderLayer<AnimalRenderState, AnimalModel> {
	private static final Identifier TEXTURE = AnimalType.id("textures/entity/pet_collar.png");

	CollarLayer(RenderLayerParent<AnimalRenderState, AnimalModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
		if (state.collar != null && !state.isInvisible) {
			draw(getParentModel(), state.entityType, state.collar, pose, collector, light, state.outlineColor);
		}
	}

	/** The model must have its pose already. */
	public static void draw(AnimalModel model, EntityType<?> type, DyeColor colour, PoseStack pose,
			SubmitNodeCollector collector, int light, int outline) {
		Collars.Collar collar = Collars.of(EntityType.getKey(type).getPath());
		if (collar == null) {
			return;
		}
		pose.pushPose();
		for (ModelPart part : collar.carriers(model.root())) {
			if (!part.visible) {
				pose.popPose();
				return;
			}
			part.translateAndRotate(pose);
		}
		collector.submitModelPart(collar.band(), pose, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY,
				null, CommonColors.TEXTURE_TINT_COLORS.pick(colour), outline);
		pose.popPose();
	}
}
