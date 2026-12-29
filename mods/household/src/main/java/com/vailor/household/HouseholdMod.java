package com.vailor.household;

import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.band.Bands;
import com.vailor.household.infrastructure.elf.ElvesComeAlong;
import com.vailor.household.infrastructure.elf.Listening;
import com.vailor.household.infrastructure.slip.SlipClicks;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class HouseholdMod implements ModInitializer {
	public static final String MOD_ID = "vailor_household";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		HouseholdContent.register();
		SlipClicks.register();
		Listening.register();
		ElvesComeAlong.register();
		Bands.register();
		LOGGER.info("Household ready");
	}
}
