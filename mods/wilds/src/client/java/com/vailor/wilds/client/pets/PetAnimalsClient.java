package com.vailor.wilds.client.pets;

import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.birds.CageBirds;
import com.vailor.wilds.infrastructure.pets.cats.HouseCats;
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
		PetRenderer.register(PetAnimals.DOBERMAN, DogModel::new, DogModel::createDoberman, 0.5F, 0.4F,
				"doberman_black", "doberman_brown", "doberman_blue");
		PetRenderer.register(PetAnimals.POMERANIAN, DogModel::new, DogModel::createPomeranian, 0.5F, 0.3F,
				"pomeranian_orange", "pomeranian_cream", "pomeranian_black", "pomeranian_white");
		PetRenderer.register(PetAnimals.STABYHOUN, DogModel::new, DogModel::createStabyhoun, 0.5F, 0.4F,
				"stabyhoun_black", "stabyhoun_brown", "stabyhoun_orange");
		PetRenderer.register(PetAnimals.HUSKY, DogModel::new, DogModel::createHusky, 0.5F, 0.45F,
				"husky_grey", "husky_black", "husky_red", "husky_white");
		PetRenderer.register(PetAnimals.CORGI, DogModel::new, DogModel::createCorgi, 0.5F, 0.35F,
				"corgi_red", "corgi_sable", "corgi_tricolour");
		PetRenderer.register(PetAnimals.DACHSHUND, DogModel::new, DogModel::createDachshund, 0.5F, 0.3F,
				"dachshund_red", "dachshund_black_tan", "dachshund_chocolate", "dachshund_cream");
		PetRenderer.register(PetAnimals.GREYHOUND, DogModel::new, DogModel::createGreyhound, 0.5F, 0.4F,
				"greyhound_fawn", "greyhound_brindle", "greyhound_blue", "greyhound_patched");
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
		PetRenderer.register(HouseCats.MAINE_COON, HouseCatModel::new, HouseCatModel::createMaineCoon, 0.5F, 0.4F,
				"maine_coon_brown", "maine_coon_silver", "maine_coon_red");
		PetRenderer.register(HouseCats.SPHYNX, HouseCatModel::new, HouseCatModel::createSphynx, 0.5F, 0.4F,
				"sphynx_pink", "sphynx_gray", "sphynx_patched");
		PetRenderer.register(HouseCats.BENGAL, HouseCatModel::new, HouseCatModel::createBengal, 0.5F, 0.4F,
				"bengal_golden", "bengal_snow", "bengal_silver");
		PetRenderer.register(HouseCats.SCOTTISH_FOLD, HouseCatModel::new, HouseCatModel::createScottishFold, 0.5F, 0.4F,
				"scottish_fold_gray", "scottish_fold_tabby", "scottish_fold_cream");
		PetRenderer.register(CageBirds.BUDGIE, LittleParrotModel::new, LittleParrotModel::createBudgie, 0.5F, 0.2F,
				"budgie_green", "budgie_blue", "budgie_yellow");
		PetRenderer.register(CageBirds.COCKATIEL, LittleParrotModel::new, LittleParrotModel::createCockatiel, 0.5F, 0.2F,
				"cockatiel_gray", "cockatiel_lutino");
		PetRenderer.register(HomePets.LOP_RABBIT, PetRabbitModel::new, PetRabbitModel::createLop, 0.5F, 0.3F,
				"lop_rabbit_brown", "lop_rabbit_gray", "lop_rabbit_cream");
		PetRenderer.register(HomePets.ANGORA_RABBIT, PetRabbitModel::new, PetRabbitModel::createAngora, 0.5F, 0.35F,
				"angora_rabbit_white", "angora_rabbit_gray", "angora_rabbit_fawn");
		ShoulderPetLayer.register();
		PetCollars.register();
	}
}
