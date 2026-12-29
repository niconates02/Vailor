package com.vailor.dread.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Feeling;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;

/** The player's choice of how much of their dread they feel: a button among the game's accessibility options, kept in config/vailor_dread.json. */
public final class FeelingOption {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vailor_dread.json");
	private static final String KEY = "feeling";
	private static final Codec<Feeling> CODEC = Codec.STRING.xmap(FeelingOption::parse, Enum::name);
	private static Feeling chosen = load();

	public static final OptionInstance<Feeling> BUTTON = new OptionInstance<>("options.vailor_dread.feeling",
			OptionInstance.cachedConstantTooltip(Component.translatable("options.vailor_dread.feeling.tooltip")),
			(caption, value) -> Component.translatable("options.vailor_dread.feeling." + value.name().toLowerCase(Locale.ROOT)),
			new OptionInstance.Enum<>(List.of(Feeling.values()), CODEC), chosen, FeelingOption::choose);

	private FeelingOption() {
	}

	static Feeling chosen() {
		return chosen;
	}

	private static void choose(Feeling feeling) {
		chosen = feeling;
		JsonObject json = new JsonObject();
		json.addProperty(KEY, feeling.name().toLowerCase(Locale.ROOT));
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, json + "\n");
		} catch (IOException e) {
			DreadMod.LOGGER.warn("Could not save {}", FILE, e);
		}
	}

	private static Feeling load() {
		try {
			return Files.exists(FILE) ? parse(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject().get(KEY).getAsString()) : Feeling.FULL;
		} catch (IOException | JsonParseException | IllegalStateException | NullPointerException e) {
			DreadMod.LOGGER.warn("Could not read {}", FILE, e);
			return Feeling.FULL;
		}
	}

	private static Feeling parse(String name) {
		for (Feeling feeling : Feeling.values()) {
			if (feeling.name().equalsIgnoreCase(name)) {
				return feeling;
			}
		}
		return Feeling.FULL;
	}
}
