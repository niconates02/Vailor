package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.client.pets.PetRenderer;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;

/** Models of the animals in {@code ForestAnimals}. */
public final class ForestAnimalsClient {
	private ForestAnimalsClient() {
	}

	public static void register() {
		BearRenderer.register();
		GestureRenderer.registerWithYoung("deer_fawn", ForestAnimals.DEER, DeerModel::new, DeerModel::createLayer, 0.5F, 0.5F,
				"deer", "deer_doe", "deer_autumn", "deer_autumn_doe");
		GestureRenderer.registerWithYoung("boar_piglet", ForestAnimals.BOAR, BoarModel::new, BoarModel::createLayer, 0.45F, 0.5F,
				"boar");
		PetRenderer.register(ForestAnimals.RACCOON, RaccoonModel::new, RaccoonModel::createLayer, 0.5F, 0.3F, "raccoon");
		PetRenderer.register(ForestAnimals.OWL, OwlModel::new, OwlModel::createLayer, 0.5F, 0.25F, "owl", "owl_snowy", "owl_autumn");
		GestureRenderer.registerWithYoung("moose_calf", ForestAnimals.MOOSE, MooseModel::new, MooseModel::createLayer, 0.5F, 1,
				"moose", "moose_cow");
		GestureRenderer.registerWithYoung("eagle_young", ForestAnimals.EAGLE, EagleModel::new, EagleModel::createLayer, 0.5F, 0.4F,
				"eagle");
		GestureRenderer.register(ForestAnimals.SKUNK, SkunkModel::new, SkunkModel::createLayer, 0.5F, 0.3F, "skunk");
		GestureRenderer.register(ForestAnimals.SNAKE, SnakeModel::new, SnakeModel::createLayer, 0.5F, 0.2F, "snake", "snake_adder");
		GestureRenderer.registerWithYoung("duckling", ForestAnimals.DUCK, DuckModel::new, DuckModel::createLayer, 0.5F, 0.25F,
				"duck", "duck_hen", "duck_wood");
		GestureRenderer.register(ForestAnimals.SQUIRREL, SquirrelModel::new, SquirrelModel::createLayer, 0.5F, 0.2F, "squirrel", "squirrel_grey",
				"squirrel_autumn");
		GestureRenderer.register(ForestAnimals.WOODPECKER, WoodpeckerModel::new, WoodpeckerModel::createLayer, 0.5F, 0.2F,
				"woodpecker", "woodpecker_green");
	}
}
