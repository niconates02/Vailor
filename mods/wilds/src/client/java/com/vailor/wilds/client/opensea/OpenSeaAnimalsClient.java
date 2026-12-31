package com.vailor.wilds.client.opensea;

import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.client.ocean.DeepSquidModel;
import com.vailor.wilds.client.ocean.JellyfishModel;
import com.vailor.wilds.client.ocean.MantaRayModel;
import com.vailor.wilds.client.ocean.OctopusModel;
import com.vailor.wilds.client.ocean.WhaleSharkModel;
import com.vailor.wilds.infrastructure.opensea.MantaRay;
import com.vailor.wilds.infrastructure.opensea.Octopus;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimals;
import com.vailor.wilds.infrastructure.opensea.WhaleShark;

/** Models of the animals in {@code OpenSeaAnimals}. */
public final class OpenSeaAnimalsClient {
	private OpenSeaAnimalsClient() {
	}

	public static void register() {
		AnimalRenderer.register(OpenSeaAnimals.MANTA_RAY, OpenSeaRenderer<MantaRay>::new, MantaRayModel::new, MantaRayModel::createLayer, 0.5F, 1.2F,
				AnimalRenderer.looks(null, "manta_ray", "manta_ray_black"));
		AnimalRenderer.register(OpenSeaAnimals.WHALE_SHARK, OpenSeaRenderer<WhaleShark>::new, WhaleSharkModel::new, WhaleSharkModel::createLayer, 0.4F, 1.4F,
				AnimalRenderer.looks(null, "whale_shark"));
		AnimalRenderer.register(OpenSeaAnimals.JELLYFISH, JellyfishRenderer::new, JellyfishModel::new, JellyfishModel::createLayer, 0.5F, 0.3F,
				AnimalRenderer.looks(null, "jellyfish_pink", "jellyfish_blue", "jellyfish_orange"));
		AnimalRenderer.register(OpenSeaAnimals.OCTOPUS, OpenSeaRenderer<Octopus>::new, OctopusModel::new, OctopusModel::createLayer, 0.5F, 0.4F,
				AnimalRenderer.looks(null, "octopus_red", "octopus_sand", "octopus_coral"));
		AnimalRenderer.register(OpenSeaAnimals.GIANT_SQUID, DeepSquidRenderer::plain, DeepSquidModel::new, DeepSquidModel::createGiant, 0.4F, 0.9F,
				AnimalRenderer.looks(null, "giant_squid"));
		AnimalRenderer.register(OpenSeaAnimals.COLOSSAL_SQUID, DeepSquidRenderer::withEyeLight, DeepSquidModel::new, DeepSquidModel::createColossal, 0.4F, 1.4F,
				AnimalRenderer.looks(null, "colossal_squid"));
	}
}
