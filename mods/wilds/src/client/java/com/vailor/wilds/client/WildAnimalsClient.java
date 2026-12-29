package com.vailor.wilds.client;

import com.vailor.wilds.client.desert.DesertAnimalsClient;
import com.vailor.wilds.client.forest.ForestAnimalsClient;
import com.vailor.wilds.client.jungle.JungleAnimalsClient;
import com.vailor.wilds.client.kit.JawsControls;
import com.vailor.wilds.client.mounts.MountAnimalsClient;
import com.vailor.wilds.client.ocean.OceanAnimalsClient;
import com.vailor.wilds.client.pets.PetAnimalsClient;
import com.vailor.wilds.client.river.RiverAnimalsClient;
import com.vailor.wilds.client.savanna.SavannaAnimalsClient;

/** Models and controls of every group of real animals. */
final class WildAnimalsClient {
	private WildAnimalsClient() {
	}

	static void register() {
		JawsControls.register();
		RiverAnimalsClient.register();
		SavannaAnimalsClient.register();
		ForestAnimalsClient.register();
		JungleAnimalsClient.register();
		OceanAnimalsClient.register();
		DesertAnimalsClient.register();
		PetAnimalsClient.register();
		MountAnimalsClient.register();
	}
}
