package com.vailor.household.client;

import com.vailor.household.infrastructure.HouseholdContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.WritableRegistry;

public final class HouseholdClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(ElfModel.LAYER, ElfModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ElfModel.CLOTH_LAYER, ElfModel::createClothLayer);
		ModelLayerRegistry.registerModelLayer(ElfModel.SHACKLES_LAYER, ShacklesModel::createLayer);
		ModelLayerRegistry.registerModelLayer(ElfModel.PACK_LAYER, ElfModel::createPackLayer);
		ModelLayerRegistry.registerModelLayer(ElfModel.HAIR_LAYER, ElfModel::createHairLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, HouseholdContent.ELF, ElfRenderer::new);

		var screens = (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, HouseholdContent.SLIP_MENU, SlipScreen::new);
		MenuScreens.register(screens, HouseholdContent.ELF_MENU, ElfScreen::new);
		ClientTickEvents.END_CLIENT_TICK.register(PlacesShown::tick);
	}
}
