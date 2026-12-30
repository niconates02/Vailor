package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.StonewakeContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Composition root of what only the player's own game needs. */
public final class StonewakeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(HayGolemModel.LAYER, HayGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ClayGolemModel.LAYER, ClayGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(MossyGolemModel.LAYER, MossyGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(AmethystGolemModel.LAYER, AmethystGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ObsidianGolemModel.LAYER, ObsidianGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SwampGolemModel.LAYER, SwampGolemModel::createLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.HAY_GOLEM, HayGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.CLAY_GOLEM, ClayGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.MOSSY_GOLEM, MossyGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.AMETHYST_GOLEM, AmethystGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.SWAMP_GOLEM, SwampGolemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StonewakeContent.OBSIDIAN_GOLEM, ObsidianGolemRenderer::new);
	}
}
