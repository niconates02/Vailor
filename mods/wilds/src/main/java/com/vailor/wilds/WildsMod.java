package com.vailor.wilds;

import com.vailor.wilds.dryland.infrastructure.DrylandContent;
import com.vailor.wilds.infrastructure.ArrivingHerds;
import com.vailor.wilds.infrastructure.LevelHerds;
import com.vailor.wilds.infrastructure.WildAnimals;
import com.vailor.wilds.infrastructure.WildsEntities;
import com.vailor.wilds.infrastructure.WildsSounds;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class WildsMod implements ModInitializer {
	public static final String MOD_ID = "vailor_wilds";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		WildsSounds.register();
		WildsEntities.register();
		LevelHerds.register();
		WildAnimals.register();
		ArrivingHerds.register();
		WildsPlants.register();
		ReefContent.register();
		DrylandContent.register();
		// If another context ever needs to react to herds, publish on the core bus from here.
		LevelHerds.onMoodChanged((level, change) -> LOGGER.debug("Herd {} went from {} to {} at {}",
				change.herdId(), change.from(), change.to(), change.centre()));
		LOGGER.info("Wilds ready");
	}
}
