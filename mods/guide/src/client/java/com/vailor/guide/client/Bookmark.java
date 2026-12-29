package com.vailor.guide.client;

import com.vailor.guide.GuideMod;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** The page read last, kept as an address in a small file of this player's own. */
final class Bookmark {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vailor_guide_bookmark.txt");
	private static String at;

	private Bookmark() {
	}

	static String get() {
		if (at == null) {
			try {
				at = Files.exists(FILE) ? Files.readString(FILE).strip() : "";
			} catch (IOException e) {
				GuideMod.LOGGER.warn("The guide's bookmark cannot be read", e);
				at = "";
			}
		}
		return at;
	}

	static void set(String address) {
		if (address.equals(get())) {
			return;
		}
		at = address;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, address);
		} catch (IOException e) {
			GuideMod.LOGGER.warn("The guide's bookmark cannot be kept", e);
		}
	}
}
