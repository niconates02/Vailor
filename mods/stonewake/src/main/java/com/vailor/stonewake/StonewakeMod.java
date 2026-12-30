package com.vailor.stonewake;

import com.vailor.stonewake.infrastructure.StonewakeContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class StonewakeMod implements ModInitializer {
	public static final String MOD_ID = "vailor_stonewake";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		StonewakeContent.register();
		LOGGER.info("Stonewake ready");
	}
}
