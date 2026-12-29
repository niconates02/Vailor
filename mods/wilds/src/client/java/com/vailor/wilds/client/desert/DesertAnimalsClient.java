package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.desert.Beetle;
import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.desert.Rattlesnake;
import com.vailor.wilds.infrastructure.desert.Roadrunner;
import com.vailor.wilds.infrastructure.desert.Snail;

/** Models of the animals in {@code DesertAnimals}. */
public final class DesertAnimalsClient {
	private DesertAnimalsClient() {
	}

	public static void register() {
		AnimalRenderer.register(DesertAnimals.SCORPION, ScorpionRenderer::new, ScorpionModel::new, ScorpionModel::createLayer, 0.5F,
				0.2F, AnimalRenderer.looks(null, "scorpion", "scorpion_black"));
		AnimalRenderer.register(DesertAnimals.RATTLESNAKE, DesertRenderer<Rattlesnake>::new, RattlesnakeModel::new,
				RattlesnakeModel::createLayer, 0.5F, 0.25F, AnimalRenderer.looks(null, "rattlesnake"));
		AnimalRenderer.register(DesertAnimals.ROADRUNNER, DesertRenderer<Roadrunner>::new, RoadrunnerModel::new,
				RoadrunnerModel::createLayer, 0.5F, 0.25F, AnimalRenderer.looks(null, "roadrunner"));
		AnimalRenderer.register(DesertAnimals.LIZARD, LizardRenderer::new, LizardModel::new, LizardModel::createLayer, 0.5F, 0.2F,
				AnimalRenderer.looks(null, "lizard", "lizard_olive", "lizard_collared"));
		AnimalRenderer.register(DesertAnimals.SNAIL, DesertRenderer<Snail>::new, SnailModel::new, SnailModel::createLayer, 0.5F, 0.12F,
				AnimalRenderer.looks(null, "snail", "snail_yellow", "snail_dark"));
		AnimalRenderer.register(DesertAnimals.BEETLE, DesertRenderer<Beetle>::new, BeetleModel::new, BeetleModel::createLayer, 0.5F, 0.12F,
				AnimalRenderer.looks(null, "beetle_ladybird", "beetle_stag", "beetle_rhinoceros", "beetle_jewel", "beetle_scarab"));
	}
}
