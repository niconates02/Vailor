package com.vailor.harvest.client;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.client.StationRenderer.Layout;
import com.vailor.harvest.infrastructure.cooking.StationBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public final class HarvestClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		showFood("cutting_board", new Layout(1, 0, 0.14F, 0.5F));
		showFood("skillet", new Layout(1, 0, 0.1F, 0.45F));
		showFood("clay_oven", new Layout(3, 0.2F, 0.3F, 0.3F));
	}

	/** The game finds a renderer by the id of its block entity type. */
	private static void showFood(String station, Layout layout) {
		BlockEntityRendererProvider<StationBlockEntity, StationRenderer.State> renderer =
				context -> new StationRenderer(context, layout);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, HarvestMod.id(station), renderer);
	}
}
