package com.vailor.encore.client;

import com.vailor.encore.infrastructure.AnimalContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** How the real animals of the votes are drawn. */
final class AnimalsClient {
	private static final MeshTransformer HALF = MeshTransformer.scaling(0.5F);
	private static final MeshTransformer YOUNG_CRAB = MeshTransformer.scaling(0.5F);
	private static final MeshTransformer OSTRICH_CHICK = MeshTransformer.scaling(0.4F);

	private AnimalsClient() {
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(PenguinModel.LAYER, PenguinModel::createLayer);
		ModelLayerRegistry.registerModelLayer(PenguinModel.YOUNG_LAYER, () -> PenguinModel.createLayer().apply(HALF));
		ModelLayerRegistry.registerModelLayer(OstrichModel.LAYER, OstrichModel::createLayer);
		ModelLayerRegistry.registerModelLayer(OstrichModel.YOUNG_LAYER, () -> OstrichModel.createLayer().apply(OSTRICH_CHICK));
		ModelLayerRegistry.registerModelLayer(VultureModel.LAYER, VultureModel::createLayer);
		ModelLayerRegistry.registerModelLayer(CrabModel.LAYER, CrabModel::createLayer);
		ModelLayerRegistry.registerModelLayer(CrabModel.YOUNG_LAYER, () -> CrabModel.createLayer().apply(YOUNG_CRAB));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, AnimalContent.PENGUIN, PenguinRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, AnimalContent.OSTRICH, OstrichRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, AnimalContent.VULTURE, VultureRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, AnimalContent.CRAB, CrabRenderer::new);
	}
}
