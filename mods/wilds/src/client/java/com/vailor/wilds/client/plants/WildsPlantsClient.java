package com.vailor.wilds.client.plants;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.plants.infrastructure.WildWood;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import com.vailor.wilds.plants.infrastructure.WildsTrees;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;

/** Everything about plants that only the client needs. */
public final class WildsPlantsClient {
	private WildsPlantsClient() {
	}

	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WildsPlants.ROLLING_TUMBLEWEED,
				TumbleweedRenderer::new);
		for (WildWood wood : WildsTrees.ALL) {
			ModelLayerLocation boat = layer("boat/" + wood.name());
			ModelLayerLocation chestBoat = layer("chest_boat/" + wood.name());
			ModelLayerRegistry.registerModelLayer(boat, BoatModel::createBoatModel);
			ModelLayerRegistry.registerModelLayer(chestBoat, BoatModel::createChestBoatModel);
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, wood.boats().boat(),
					context -> new BoatRenderer(context, boat));
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, wood.boats().chestBoat(),
					context -> new BoatRenderer(context, chestBoat));
		}
	}

	/** The boat's picture is found by the same name, under {@code textures/entity}. */
	private static ModelLayerLocation layer(String path) {
		return new ModelLayerLocation(Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path), "main");
	}
}
