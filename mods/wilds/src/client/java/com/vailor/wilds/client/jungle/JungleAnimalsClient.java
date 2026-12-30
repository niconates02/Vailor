package com.vailor.wilds.client.jungle;

import com.vailor.wilds.client.pets.PetRenderer;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;

/** Models of the animals in {@code JungleAnimals}. */
public final class JungleAnimalsClient {
	private JungleAnimalsClient() {
	}

	public static void register() {
		PetRenderer.register(JungleAnimals.MONKEY, MonkeyModel::new, MonkeyModel::createLayer, 0.5F, 0.3F,
				"monkey_brown", "monkey_golden", "monkey_dark");
		PetRenderer.register(JungleAnimals.MACAW, JungleBirdModel::new, JungleBirdModel::createMacaw, 0.5F, 0.25F,
				"macaw_scarlet", "macaw_blue", "macaw_green", "macaw_hyacinth");
		PetRenderer.register(JungleAnimals.TOUCAN, JungleBirdModel::new, JungleBirdModel::createToucan, 0.5F, 0.25F,
				"toucan", "toucan_keel");
		PetRenderer.register(JungleAnimals.TIGER, TigerModel::new, TigerModel::createLayer, 0.5F, 0.7F,
				"tiger", "tiger_white");
		PetRenderer.register(JungleAnimals.GORILLA, GorillaModel::new, GorillaModel::createLayer, 0.5F, 0.8F,
				"gorilla", "gorilla_silverback");
		PetRenderer.register(JungleAnimals.ANACONDA, AnacondaModel::new, AnacondaModel::createLayer, 0.4F, 0.6F, "anaconda");
		PetRenderer.register(JungleAnimals.BUTTERFLY, ButterflyModel::new, ButterflyModel::createLayer, 0.5F, 0.1F,
				"butterfly_monarch", "butterfly_morpho", "butterfly_swallowtail", "butterfly_cabbage_white",
				"butterfly_peacock", "butterfly_brimstone", "butterfly_red_admiral", "butterfly_birdwing");
	}
}
