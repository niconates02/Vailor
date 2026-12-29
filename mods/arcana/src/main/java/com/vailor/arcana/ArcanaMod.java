package com.vailor.arcana;

import com.vailor.arcana.infrastructure.ArcanaContent;
import com.vailor.arcana.infrastructure.PlayerAttunement;
import com.vailor.arcana.infrastructure.ritual.RitualLibrary;
import com.vailor.arcana.infrastructure.ward.RaiseWardEffect;
import com.vailor.arcana.infrastructure.ward.Wards;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.resource.v1.DataResourceLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class ArcanaMod implements ModInitializer {
	public static final String MOD_ID = "vailor_arcana";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ArcanaContent.register();
		PlayerAttunement.register();
		RaiseWardEffect.register();
		DataResourceLoader.get().registerReloadListener(id("rituals"), new RitualLibrary());
		Wards.publish();
		ServerTickEvents.END_LEVEL_TICK.register(Wards::tick);
		LOGGER.info("Arcana ready");
	}
}
