package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;

/** Models of the animals in {@code OceanAnimals}. */
public final class OceanAnimalsClient {
	private OceanAnimalsClient() {
	}

	public static void register() {
		AnimalRenderer.register(OceanAnimals.GREAT_WHITE_SHARK, SharkModel::new, SharkModel::createGreatWhite, 0.5F, 0.9F,
				"great_white_shark", "tiger_shark");
		AnimalRenderer.register(OceanAnimals.HAMMERHEAD_SHARK, SharkModel::new, SharkModel::createHammerhead, 0.5F, 0.7F,
				"hammerhead_shark");
		register(OceanAnimals.ORCA, OrcaModel::new, OrcaModel::createLayer, 0.5F, 1.1F, AnimalRenderer.looks(null, "orca"));
		register(OceanAnimals.WHALE, WhaleModel::new, WhaleModel::createLayer, 0.45F, 2.2F, AnimalRenderer.looks(null, "whale"));
		register(OceanAnimals.SPERM_WHALE, WhaleModel::new, WhaleModel::createSpermWhale, 0.45F, 2.2F,
				AnimalRenderer.looks(null, "sperm_whale"));
		register(OceanAnimals.NARWHAL, WhaleModel::new, WhaleModel::createNarwhal, 0.5F, 0.6F,
				AnimalRenderer.looks(null, "narwhal", "narwhal"));
		register(OceanAnimals.SEAL, SealModel::new, SealModel::createLayer, 0.5F, 0.5F,
				AnimalRenderer.looks("seal_pup", "seal", "seal_spotted", "seal_dark"));
		register(OceanAnimals.STINGRAY, StingrayModel::new, StingrayModel::createLayer, 0.5F, 0.4F,
				AnimalRenderer.looks(null, "stingray", "stingray_grey", "stingray_eagle"));
		register(OceanAnimals.WALRUS, WalrusModel::new, WalrusModel::createLayer, 0.5F, 0.8F,
				AnimalRenderer.looks("walrus_calf", "walrus", "walrus_pink"));
	}

	private static <T extends SeaAnimal> void register(EntityType<T> type, Function<ModelPart, AnimalModel> model,
			Supplier<LayerDefinition> layer, float babyScale, float shadow, AnimalRenderer.Looks looks) {
		AnimalRenderer.register(type, OceanRenderer<T>::new, model, layer, babyScale, shadow, looks);
	}
}
