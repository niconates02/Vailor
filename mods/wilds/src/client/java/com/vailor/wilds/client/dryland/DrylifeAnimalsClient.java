package com.vailor.wilds.client.dryland;

import com.vailor.wilds.client.behaviour.GestureRenderer;
import com.vailor.wilds.infrastructure.drylife.DrylifeAnimals;

/** Models of the animals in {@code DrylifeAnimals}. */
public final class DrylifeAnimalsClient {
	private DrylifeAnimalsClient() {
	}

	public static void register() {
		GestureRenderer.register(DrylifeAnimals.COYOTE, WildDogModel::new, WildDogModel::createCoyote, 0.5F, 0.4F, "coyote", "coyote_red");
		GestureRenderer.register(DrylifeAnimals.JACKAL, WildDogModel::new, WildDogModel::createJackal, 0.5F, 0.35F, "jackal", "jackal_black");
		GestureRenderer.registerWithYoung("bighorn_lamb", DrylifeAnimals.BIGHORN, BighornModel::new, BighornModel::createLayer, 0.5F, 0.6F,
				"bighorn", "bighorn_ewe");
	}
}
