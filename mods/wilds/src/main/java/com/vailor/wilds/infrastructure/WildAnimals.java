package com.vailor.wilds.infrastructure;

import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.kit.Jaws;
import com.vailor.wilds.infrastructure.mounts.MountAnimals;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;

/** Every group of real animals. Each group registers its own, so adding one touches only its group. */
public final class WildAnimals {
	private WildAnimals() {
	}

	public static void register() {
		Jaws.register();
		RiverAnimals.register();
		SavannaAnimals.register();
		ForestAnimals.register();
		JungleAnimals.register();
		OceanAnimals.register();
		DesertAnimals.register();
		PetAnimals.register();
		MountAnimals.register();
	}
}
