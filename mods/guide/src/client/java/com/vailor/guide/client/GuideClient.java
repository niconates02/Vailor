package com.vailor.guide.client;

import com.vailor.guide.infrastructure.OpenBook;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;

/** Opens the book when the server says so. */
public final class GuideClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PictureInPictureRendererRegistry.register(context -> new PlanPicture());
		ClientPlayNetworking.registerGlobalReceiver(OpenBook.TYPE, (payload, context) -> context.client().gui.setScreen(new GuideScreen(payload)));
	}
}
