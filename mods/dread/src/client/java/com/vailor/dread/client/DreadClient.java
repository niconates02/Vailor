package com.vailor.dread.client;

import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.Wight;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;

public final class DreadClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LensSight.register();
		FeltDread.register();
		ModelLayerRegistry.registerModelLayer(TarrierModel.LAYER, TarrierModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SemblantModel.LAYER, SemblantModel::createLayer);
		ModelLayerRegistry.registerModelLayer(UndermireModel.LAYER, UndermireModel::createLayer);
		ModelLayerRegistry.registerModelLayer(LatchwightModel.LAYER, LatchwightModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SnuffwickModel.LAYER, SnuffwickModel::createLayer);
		ModelLayerRegistry.registerModelLayer(CortegeModel.LAYER, CortegeModel::createLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.TARRIER, TarrierRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.SEMBLANT, SemblantRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.UNDERMIRE, UndermireRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.LATCHWIGHT, LatchwightRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.SNUFFWICK, SnuffwickRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DreadContent.CORTEGE, CortegeRenderer::new);
		for (EntityType<Wight> kind : DreadContent.WIGHTS) {
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, kind, context -> new WightRenderer(context, kind.getHeight()));
		}
	}
}
