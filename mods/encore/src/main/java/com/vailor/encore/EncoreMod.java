package com.vailor.encore;

import com.vailor.encore.infrastructure.EncoreContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class EncoreMod implements ModInitializer {
	public static final String MOD_ID = "vailor_encore";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		EncoreContent.register();
		LOGGER.info("Encore ready");
	}
}
