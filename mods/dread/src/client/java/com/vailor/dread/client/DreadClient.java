package com.vailor.dread.client;

import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.WightKind;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

public final class DreadClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LensSight.register();
		FeltDread.register();
		ModelLayerRegistry.registerModelLayer(TarrierModel.LAYER, TarrierModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SemblantModel.LAYER, SemblantModel::createLayer);
		ModelLayerRegistry.registerModelLayer(UndermireModel.LAYER, UndermireModel::createLayer);
		ModelLayerRegistry.registerModelLayer(FacedLatchwightModel.LAYER, FacedLatchwightModel.CUT::layer);
		ModelLayerRegistry.registerModelLayer(TallWightModel.LAYER, TallWightModel.CUT::layer);
		ModelLayerRegistry.registerModelLayer(CrawlingWightModel.LAYER, CrawlingWightModel.CUT::layer);
		ModelLayerRegistry.registerModelLayer(SquattingWightModel.LAYER, SquattingWightModel.CUT::layer);
		ModelLayerRegistry.registerModelLayer(SnuffwickModel.LAYER, SnuffwickModel::createLayer);
		ModelLayerRegistry.registerModelLayer(CortegeModel.LAYER, CortegeModel::createLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.TARRIER, TarrierRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.SEMBLANT, SemblantRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.UNDERMIRE, UndermireRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.LATCHWIGHT, FacedLatchwightRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.SNUFFWICK, SnuffwickRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.CORTEGE, CortegeRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.TALL_WIGHT, context -> ForestWightRenderer.of(context, WightKind.TALL));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.CRAWLING_WIGHT, context -> ForestWightRenderer.of(context, WightKind.CRAWLING));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.SQUATTING_WIGHT, context -> ForestWightRenderer.of(context, WightKind.SQUATTING));
	}
}
