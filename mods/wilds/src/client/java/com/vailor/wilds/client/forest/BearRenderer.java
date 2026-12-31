package com.vailor.wilds.client.forest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.behaviour.GestureRenderState;
import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.forest.Bear;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** A bear, with its spiked plates over the coat. */
final class BearRenderer extends GestureRenderer<Bear> {
	private static final ModelLayerLocation ARMOUR = new ModelLayerLocation(AnimalType.id("bear"), "armor");
	private static final Identifier TEXTURE = AnimalType.id("textures/entity/bear_armor.png");

	private BearRenderer(Parts parts) {
		super(parts);
		addLayer(new Armour(this, new BearModel(parts.context().bakeLayer(ARMOUR))));
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(ARMOUR,
				() -> BearModel.createArmour().apply(MeshTransformer.scaling(AnimalType.grown(ForestAnimals.BEAR))));
		register(ForestAnimals.BEAR, BearRenderer::new, BearModel::new, BearModel::createLayer, 0.5F, 0.7F,
				looks(null, "bear", "bear_black", "bear_cinnamon", "bear_spirit", "bear_sun", "bear_moon", "bear_rust"));
	}

	private static final class Armour extends RenderLayer<AnimalRenderState, AnimalModel> {
		private final BearModel model;

		private Armour(RenderLayerParent<AnimalRenderState, AnimalModel> renderer, BearModel model) {
			super(renderer);
			this.model = model;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
			if (((GestureRenderState) state).armoured) {
				coloredCutoutModelCopyLayerRender(model, TEXTURE, pose, collector, light, state, -1, 1);
			}
		}
	}
}
