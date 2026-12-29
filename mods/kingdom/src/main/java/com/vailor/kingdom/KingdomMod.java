package com.vailor.kingdom;

import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.data.KingdomDataLoader;
import com.vailor.kingdom.infrastructure.person.Bells;
import com.vailor.kingdom.infrastructure.person.Followers;
import com.vailor.kingdom.infrastructure.person.Peace;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.style.StyleContent;
import com.vailor.kingdom.infrastructure.ui.Pointers;
import com.vailor.kingdom.infrastructure.ui.RealmCommand;
import com.vailor.kingdom.infrastructure.ui.ScreenPayload;
import com.vailor.kingdom.infrastructure.work.Recipes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.DataResourceLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class KingdomMod implements ModInitializer {
	public static final String MOD_ID = "vailor_kingdom";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		KingdomContent.register();
		StyleContent.register();
		DataResourceLoader.get().registerReloadListener(id("data"), new KingdomDataLoader());
		Recipes.register();
		Realms.register();
		Followers.register();
		Peace.register();
		Bells.register();
		Pointers.register();
		ScreenPayload.register();
		RealmCommand.register();
		LOGGER.info("Kingdom ready");
	}
}
