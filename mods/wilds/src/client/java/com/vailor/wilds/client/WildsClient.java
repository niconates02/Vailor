package com.vailor.wilds.client;

import com.vailor.wilds.client.plants.WildsPlantsClient;
import com.vailor.wilds.client.sandstorm.SandstormView;
import com.vailor.wilds.infrastructure.WildsEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

public final class WildsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(ThrumhornModel.ADULT, () -> ThrumhornModel.createLayer(false));
		ModelLayerRegistry.registerModelLayer(ThrumhornModel.BABY, () -> ThrumhornModel.createLayer(true));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WildsEntities.THRUMHORN, ThrumhornRenderer::new);
		WildAnimalsClient.register();
		WildsPlantsClient.register();
		SandstormView.register();
	}
}
