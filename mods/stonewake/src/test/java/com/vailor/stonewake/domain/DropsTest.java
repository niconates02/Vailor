package com.vailor.stonewake.domain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Building golems and breaking them again must never pay. */
class DropsTest {
	/** @param price what went into one, counted in what it drops: a block of clay is four balls */
	@ParameterizedTest
	@CsvSource({"hay_golem,wheat,9", "clay_golem,clay_ball,4", "amethyst_golem,amethyst_shard,8", "mossy_golem,mossy_cobblestone,2",
			"small_obsidian_golem,obsidian,1", "obsidian_golem,obsidian,2", "great_obsidian_golem,obsidian,3", "great_obsidian_golem,crying_obsidian,1"})
	void noGolemDropsMoreThanItCost(String golem, String item, int price) throws IOException {
		int most = 0;
		for (JsonElement pool : table(golem).getAsJsonArray("pools")) {
			for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
				JsonObject drop = entry.getAsJsonObject();
				if (drop.get("name").getAsString().equals("minecraft:" + item)) {
					most += drop.has("modifier") ? drop.getAsJsonObject("modifier").getAsJsonObject("count").get("max").getAsInt() : 1;
				}
			}
		}
		assertTrue(most > 0 && most <= price, golem + " drops up to " + most + " " + item + " and cost " + price);
	}

	private static JsonObject table(String golem) throws IOException {
		String path = "/data/vailor_stonewake/loot_table/entities/" + golem + ".json";
		try (Reader reader = new InputStreamReader(Objects.requireNonNull(DropsTest.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}
}
