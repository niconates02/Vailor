package com.vailor.wilds.client.savanna;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;

/** Models of the animals in {@code SavannaAnimals}. */
public final class SavannaAnimalsClient {
	private SavannaAnimalsClient() {
	}

	public static void register() {
		GestureRenderer.register(SavannaAnimals.ELEPHANT, ElephantModel::new, ElephantModel::createLayer, 0.45F, 1.4F,
				"elephant", "elephant_matriarch");
		GestureRenderer.register(SavannaAnimals.LION, LionModel::new, LionModel::createLayer, 0.5F, 0.7F, "lion", "lioness");
		GestureRenderer.register(SavannaAnimals.ZEBRA, ZebraModel::new, ZebraModel::createLayer, 0.5F, 0.7F, "zebra");
		GestureRenderer.registerWithYoung("gazelle_fawn", SavannaAnimals.GAZELLE, GazelleModel::new, GazelleModel::createLayer, 0.5F, 0.4F,
				"gazelle", "gazelle");
		GestureRenderer.registerWithYoung("warthog_piglet", SavannaAnimals.WARTHOG, WarthogModel::new, WarthogModel::createLayer, 0.45F, 0.5F,
				"warthog");
		GestureRenderer.register(SavannaAnimals.GIRAFFE, GiraffeModel::new, GiraffeModel::createLayer, 0.5F, 0.8F, "giraffe");
		GestureRenderer.registerWithYoung("bison_calf", SavannaAnimals.BISON, BisonModel::new, BisonModel::createLayer, 0.5F, 0.9F,
				"bison", "bison_dark", "bison_white");
		GestureRenderer.register(SavannaAnimals.RHINO, RhinoModel::new, RhinoModel::createLayer, 0.5F, 1.1F, "rhino");
		GestureRenderer.register(SavannaAnimals.HYENA, HyenaModel::new, HyenaModel::createLayer, 0.5F, 0.5F, "hyena");
	}
}
