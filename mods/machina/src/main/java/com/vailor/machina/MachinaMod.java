package com.vailor.machina;

import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.gremlin.GremlinContent;
import com.vailor.machina.infrastructure.metal.MetalContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class MachinaMod implements ModInitializer {
	public static final String MOD_ID = "vailor_machina";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		MachinaContent.register();
		MetalContent.register();
		GremlinContent.register();
		LOGGER.info("Machina ready");
	}
}
