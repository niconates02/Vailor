package com.vailor.wilds.client.pets;

import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.home.HomePets;

/** Models of the animals in {@code PetAnimals}, and pets on shoulders. */
public final class PetAnimalsClient {
	private PetAnimalsClient() {
	}

	public static void register() {
		PetRenderer.register(PetAnimals.SHEEPDOG, DogModel::new, DogModel::createSheepdog, 0.5F, 0.4F,
				"sheepdog_black", "sheepdog_red", "sheepdog_merle");
		PetRenderer.register(PetAnimals.HOUND, DogModel::new, DogModel::createHound, 0.5F, 0.4F,
				"hound_tricolour", "hound_liver", "hound_black_tan");
		PetRenderer.register(PetAnimals.TERRIER, DogModel::new, DogModel::createTerrier, 0.5F, 0.3F,
				"terrier_patched", "terrier_wheaten", "terrier_grizzle");
		PetRenderer.register(PetAnimals.MOUNTAIN_DOG, DogModel::new, DogModel::createMountainDog, 0.5F, 0.6F,
				"mountain_dog_tricolour", "mountain_dog_white", "mountain_dog_golden");
		PetRenderer.register(PetAnimals.FERRET, FerretModel::new, FerretModel::createLayer, 0.5F, 0.25F,
				"ferret_sable", "ferret_albino", "ferret_cinnamon", "ferret_silver");
		PetRenderer.register(PetAnimals.HEDGEHOG, HedgehogModel::new, HedgehogModel::createLayer, 0.5F, 0.25F,
				"hedgehog_brown", "hedgehog_grey", "hedgehog_blonde");
		PetRenderer.register(HomePets.RED_PANDA, RedPandaModel::new, RedPandaModel::createLayer, 0.5F, 0.35F,
				"red_panda_red", "red_panda_dark", "red_panda_pale");
		PetRenderer.register(HomePets.FENNEC, FennecModel::new, FennecModel::createLayer, 0.5F, 0.25F,
				"fennec_sand", "fennec_russet", "fennec_cream");
		PetRenderer.register(HomePets.TORTOISE, TortoiseModel::new, TortoiseModel::createLayer, 0.5F, 0.5F,
				"tortoise_leopard", "tortoise_dark", "tortoise_radiated");
		PetRenderer.register(HomePets.CHAMELEON, ChameleonModel::new, ChameleonModel::createLayer, 0.5F, 0.2F, "chameleon");
		PetRenderer.register(HomePets.GECKO, GeckoModel::new, GeckoModel::createLayer, 0.5F, 0.15F,
				"gecko_green", "gecko_spotted", "gecko_brown", "gecko_blue");
		PetRenderer.register(HomePets.GUINEA_PIG, GuineaPigModel::new, GuineaPigModel::createLayer, 0.5F, 0.25F,
				"guinea_pig_tricolour", "guinea_pig_golden", "guinea_pig_black", "guinea_pig_grey");
		PetRenderer.register(HomePets.HAMSTER, HamsterModel::new, HamsterModel::createLayer, 0.5F, 0.2F,
				"hamster_golden", "hamster_grey", "hamster_cream");
		ShoulderPetLayer.register();
		PetCollars.register();
	}
}
