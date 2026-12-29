package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.client.pets.PetRenderer;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;

/** Models of the animals in {@code ForestAnimals}. */
public final class ForestAnimalsClient {
	private ForestAnimalsClient() {
	}

	public static void register() {
		GestureRenderer.register(ForestAnimals.BEAR, BearModel::new, BearModel::createLayer, 0.5F, 0.9F, "bear", "bear_black");
		GestureRenderer.registerWithYoung("deer_fawn", ForestAnimals.DEER, DeerModel::new, DeerModel::createLayer, 0.5F, 0.5F,
				"deer", "deer_doe");
		GestureRenderer.registerWithYoung("boar_piglet", ForestAnimals.BOAR, BoarModel::new, BoarModel::createLayer, 0.45F, 0.5F,
				"boar");
		PetRenderer.register(ForestAnimals.RACCOON, RaccoonModel::new, RaccoonModel::createLayer, 0.5F, 0.3F, "raccoon");
		PetRenderer.register(ForestAnimals.OWL, OwlModel::new, OwlModel::createLayer, 0.5F, 0.25F, "owl", "owl_snowy");
		GestureRenderer.registerWithYoung("moose_calf", ForestAnimals.MOOSE, MooseModel::new, MooseModel::createLayer, 0.5F, 1,
				"moose", "moose_cow");
		GestureRenderer.registerWithYoung("eagle_young", ForestAnimals.EAGLE, EagleModel::new, EagleModel::createLayer, 0.5F, 0.4F,
				"eagle");
		GestureRenderer.register(ForestAnimals.SKUNK, SkunkModel::new, SkunkModel::createLayer, 0.5F, 0.3F, "skunk");
		GestureRenderer.register(ForestAnimals.SNAKE, SnakeModel::new, SnakeModel::createLayer, 0.5F, 0.2F, "snake", "snake_adder");
		GestureRenderer.registerWithYoung("duckling", ForestAnimals.DUCK, DuckModel::new, DuckModel::createLayer, 0.5F, 0.25F,
				"duck", "duck_hen");
	}
}
