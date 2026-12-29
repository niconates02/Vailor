package com.vailor.dread;

import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class DreadMod implements ModInitializer {
	public static final String MOD_ID = "vailor_dread";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		DreadContent.register();
		PlayerDread.register();
		LOGGER.info("Dread ready");
	}
}
