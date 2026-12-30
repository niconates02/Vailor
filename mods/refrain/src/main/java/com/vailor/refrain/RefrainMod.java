package com.vailor.refrain;

import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Eggs;
import com.vailor.refrain.infrastructure.Loaded;
import com.vailor.refrain.infrastructure.Meetings;
import com.vailor.refrain.infrastructure.Watchers;
import com.vailor.refrain.infrastructure.WildAllays;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class RefrainMod implements ModInitializer {
	public static final String MOD_ID = "vailor_refrain";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Colors.register();
		Eggs.register();
		Loaded.register();
		WildAllays.register();
		Meetings.register();
		Watchers.register();
		LOGGER.info("Refrain ready");
	}
}
