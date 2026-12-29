package com.vailor.harvest;

import com.vailor.harvest.infrastructure.HarvestContent;
import com.vailor.harvest.infrastructure.PlayerMeals;
import com.vailor.harvest.infrastructure.SoilInspection;
import com.vailor.harvest.infrastructure.SoilStorage;
import com.vailor.harvest.infrastructure.cooking.Cooks;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.crop.CropContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class HarvestMod implements ModInitializer {
	public static final String MOD_ID = "vailor_harvest";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		SoilStorage.register();
		PlayerMeals.register();
		Cooks.register();
		HarvestContent.register();
		CropContent.register();
		CookingContent.register();
		SoilInspection.register();
		LOGGER.info("Harvest ready");
	}
}
