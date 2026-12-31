package com.vailor.wilds.client.river;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.client.pets.PetRenderer;
import com.vailor.wilds.infrastructure.river.RiverAnimals;

/** Models of the animals in {@code RiverAnimals}. */
public final class RiverAnimalsClient {
	private RiverAnimalsClient() {
	}

	public static void register() {
		AnimalRenderer.register(RiverAnimals.ALLIGATOR, AlligatorModel::new, AlligatorModel::createLayer, 0.35F, 0.9F,
				"alligator", "alligator_pale", "alligator_mud", "alligator_river");
		GestureRenderer.register(RiverAnimals.HIPPO, HippoModel::new, HippoModel::createLayer, 0.4F, 1.1F, "hippo");
		PetRenderer.register(RiverAnimals.OTTER, OtterModel::new, OtterModel::createLayer, 0.55F, 0.35F, "otter");
		GestureRenderer.register(RiverAnimals.CAPYBARA, CapybaraModel::new, CapybaraModel::createLayer, 0.45F, 0.6F, "capybara");
		GestureRenderer.register(RiverAnimals.HERON, HeronModel::new, HeronModel::createLayer, 0.5F, 0.35F, "heron", "heron_white");
		GestureRenderer.register(RiverAnimals.SNAPPING_TURTLE, SnappingTurtleModel::new, SnappingTurtleModel::createLayer, 0.35F,
				0.55F, "snapping_turtle");
		GestureRenderer.register(RiverAnimals.BEAVER, BeaverModel::new, BeaverModel::createLayer, 0.5F, 0.45F, "beaver");
		GestureRenderer.register(RiverAnimals.KINGFISHER, KingfisherModel::new, KingfisherModel::createLayer, 0.5F, 0.2F,
				"kingfisher", "kingfisher_belted");
		AnimalRenderer.register(RiverAnimals.CATFISH, CatfishModel::new, CatfishModel::createLayer, 0.5F, 0.3F,
				"catfish", "catfish_old");
		AnimalRenderer.register(RiverAnimals.PIRANHA, PiranhaModel::new, PiranhaModel::createLayer, 0.5F, 0.15F, "piranha");
	}
}
