package com.vailor.wilds.client.dappled;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.dappled.DappledAnimals;

/** Models of the animals in {@code DappledAnimals}. */
public final class DappledAnimalsClient {
	private DappledAnimalsClient() {
	}

	public static void register() {
		GestureRenderer.register(DappledAnimals.LYNX, LynxModel::new, LynxModel::createLayer, 0.5F, 0.4F, "lynx", "lynx_grey");
		GestureRenderer.registerWithYoung("turkey_hen", DappledAnimals.TURKEY, TurkeyModel::new, TurkeyModel::createLayer, 0.5F, 0.35F,
				"turkey", "turkey_hen");
		GestureRenderer.registerWithYoung("gosling", DappledAnimals.GOOSE, GooseModel::new, GooseModel::createLayer, 0.5F, 0.4F,
				"goose", "goose_grey");
		GestureRenderer.register(DappledAnimals.GIANT_SALAMANDER, GiantSalamanderModel::new, GiantSalamanderModel::createLayer, 0.5F, 0.6F,
				"giant_salamander", "giant_salamander_rust");
		GestureRenderer.register(DappledAnimals.CRAYFISH, CrayfishModel::new, CrayfishModel::createLayer, 0.5F, 0.2F, "crayfish", "crayfish_blue");
		AnimalRenderer.register(DappledAnimals.RED_SALMON, RedSalmonModel::new, RedSalmonModel::createLayer, 0.5F, 0.3F, "red_salmon");
	}
}
