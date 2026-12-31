package com.vailor.refrain.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.AllayRenderer;

/** Composition root of what only the player's own game needs. */
public final class RefrainClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AllayRenderer allays) {
				helper.register(new Glow(allays));
			}
		});
	}
}
