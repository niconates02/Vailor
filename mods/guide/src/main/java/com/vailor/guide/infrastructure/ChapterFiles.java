package com.vailor.guide.infrastructure;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Page;
import com.vailor.guide.domain.Plan;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Reads the chapters, one file each. Anything it does not know in a file is a mistake there, and it says so. */
public final class ChapterFiles {
	public static final String FOLDER = "data/vailor_guide/chapters";

	private ChapterFiles() {
	}

	public static List<Chapter> readAll(Path folder) {
		try (Stream<Path> files = Files.list(folder)) {
			return files.filter(file -> file.toString().endsWith(".json")).map(ChapterFiles::read).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Chapter read(Path file) {
		String name = file.getFileName().toString();
		try (Reader reader = Files.newBufferedReader(file)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			known(json, Set.of("order", "needs", "icon", "pages"));
			List<Page> pages = new ArrayList<>();
			json.getAsJsonArray("pages").forEach(page -> pages.add(page(page.getAsJsonObject())));
			return new Chapter(name.substring(0, name.length() - ".json".length()), json.get("order").getAsInt(), strings(json, "needs"),
					json.get("icon").getAsString(), pages);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} catch (RuntimeException e) {
			throw new IllegalStateException("The guide's chapter " + name + " cannot be read", e);
		}
	}

	private static Page page(JsonObject json) {
		known(json, Set.of("id", "needs", "items", "recipe", "station", "creature", "plan"));
		return new Page(json.get("id").getAsString(), strings(json, "needs"), strings(json, "items"), string(json, "recipe"),
				string(json, "station"), string(json, "creature"), json.has("plan") ? plan(json.getAsJsonObject("plan")) : null);
	}

	private static Plan plan(JsonObject json) {
		known(json, Set.of("key", "front", "steps"));
		Map<Character, String> key = new HashMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey().charAt(0), entry.getValue().getAsString()));
		List<List<List<String>>> steps = new ArrayList<>();
		json.getAsJsonArray("steps").forEach(step -> steps.add(step.getAsJsonArray().asList().stream().map(slice -> strings(slice.getAsJsonArray())).toList()));
		return new Plan(key, json.has("front") && json.get("front").getAsBoolean(), steps);
	}

	private static void known(JsonObject json, Set<String> names) {
		if (!names.containsAll(json.keySet())) {
			throw new IllegalArgumentException("only " + names + " mean anything, not all of " + json.keySet());
		}
	}

	private static String string(JsonObject json, String name) {
		return json.has(name) ? json.get(name).getAsString() : "";
	}

	private static List<String> strings(JsonObject json, String name) {
		return json.has(name) ? strings(json.getAsJsonArray(name)) : List.of();
	}

	private static List<String> strings(JsonArray array) {
		return array.asList().stream().map(JsonElement::getAsString).toList();
	}
}
