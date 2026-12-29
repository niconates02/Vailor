package com.vailor.encore.client;

import com.vailor.encore.infrastructure.EncoreContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

public final class EncoreClient implements ClientModInitializer {
	private static final MeshTransformer YOUNG = MeshTransformer.scaling(0.55F);
	private static final MeshTransformer MEERKAT = MeshTransformer.scaling(0.82F);
	private static final MeshTransformer YOUNG_MEERKAT = MeshTransformer.scaling(0.5F);

	@Override
	public void onInitializeClient() {
		AnimalsClient.register();
		ModelLayerRegistry.registerModelLayer(TuffGolemModel.LAYER, TuffGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(TuffGolemModel.CLOAK_LAYER, TuffGolemModel::createCloakLayer);
		ModelLayerRegistry.registerModelLayer(GlareModel.LAYER, GlareModel::createLayer);
		ModelLayerRegistry.registerModelLayer(GlareModel.YOUNG_LAYER, () -> GlareModel.createLayer().apply(YOUNG));
		ModelLayerRegistry.registerModelLayer(MoobloomModel.LAYER, MoobloomModel::createLayer);
		ModelLayerRegistry.registerModelLayer(MoobloomModel.YOUNG_LAYER, () -> MoobloomModel.createLayer().apply(YOUNG));
		ModelLayerRegistry.registerModelLayer(RascalModel.LAYER, RascalModel::createLayer);
		ModelLayerRegistry.registerModelLayer(MeerkatModel.LAYER, () -> MeerkatModel.createLayer().apply(MEERKAT));
		ModelLayerRegistry.registerModelLayer(MeerkatModel.YOUNG_LAYER, () -> MeerkatModel.createLayer().apply(YOUNG_MEERKAT));
		ModelLayerRegistry.registerModelLayer(IceologerModel.LAYER, IceologerModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ConjuredIceModel.LAYER, ConjuredIceModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ConjuredIceModel.SHADOW_LAYER, ConjuredIceModel::createShadowLayer);
		ModelLayerRegistry.registerModelLayer(WildfireModel.LAYER, WildfireModel::createLayer);
		ModelLayerRegistry.registerModelLayer(BarnacleModel.LAYER, BarnacleModel::createLayer);
		ModelLayerRegistry.registerModelLayer(BarnacleModel.TONGUE_LAYER, BarnacleModel::createTongueLayer);
		ModelLayerRegistry.registerModelLayer(BarnacleModel.TIP_LAYER, BarnacleModel::createTipLayer);
		ModelLayerRegistry.registerModelLayer(GreatHungerModel.LAYER, GreatHungerModel::createLayer);
		ModelLayerRegistry.registerModelLayer(TermiteModel.LAYER, TermiteModel::createLayer);
		ModelLayerRegistry.registerModelLayer(TermiteModel.YOUNG_LAYER, () -> TermiteModel.createLayer().apply(YOUNG));
		ModelLayerRegistry.registerModelLayer(FirefliesModel.LAYER, FirefliesModel::createLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.TUFF_GOLEM, TuffGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.GLARE, GlareRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.MOOBLOOM, MoobloomRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.RASCAL, RascalRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.MEERKAT, MeerkatRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.ICEOLOGER, IceologerRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.CONJURED_ICE, ConjuredIceRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.WILDFIRE, WildfireRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.EMBER_WAVE, NoopRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.BARNACLE, BarnacleRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.BARNACLE_TONGUE, NoopRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.GREAT_HUNGER, GreatHungerRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.TERMITE, TermiteRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, EncoreContent.FIREFLY, FirefliesRenderer::new);
	}
}
