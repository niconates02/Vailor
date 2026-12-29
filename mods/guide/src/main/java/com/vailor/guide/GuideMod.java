package com.vailor.guide;

import com.vailor.guide.infrastructure.Gift;
import com.vailor.guide.infrastructure.GuideCommand;
import com.vailor.guide.infrastructure.GuideItem;
import com.vailor.guide.infrastructure.Library;
import com.vailor.guide.infrastructure.OpenBook;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Composition root: wires the domain to the game. No rules live here. */
public final class GuideMod implements ModInitializer {
	public static final String MOD_ID = "vailor_guide";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		GuideItem.register();
		OpenBook.register();
		GuideCommand.register();
		Gift.register();
		LOGGER.info("Guide ready, {} chapters", Library.book().chapters().size());
	}
}
