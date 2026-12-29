package com.vailor.arcana.client;

import com.vailor.arcana.ArcanaMod;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public final class ArcanaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// The game finds a renderer by the id of its block entity type.
		BlockEntityRendererProvider<OfferingPedestalBlockEntity, OfferingPedestalRenderer.State> pedestal =
				OfferingPedestalRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ArcanaMod.id("offering_pedestal"), pedestal);
	}
}
