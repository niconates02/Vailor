package com.vailor.kingdom.client;

import com.vailor.kingdom.infrastructure.KingdomContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

public final class KingdomClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(SettlerModel.SLIM, SettlerModel::createSlim);
		ModelLayerRegistry.registerModelLayer(SettlerModel.BROAD, SettlerModel::createBroad);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, KingdomContent.SETTLER, SettlerRenderer::new);
		RealmScreens.register();
	}
}
