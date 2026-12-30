package com.vailor.machina.domain.metal;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The tables under resources/metallurgy, which art/make_metal.py reads as well: a new alloy with gear is a row in two of
 * them and a run of that script.
 */
public final class Metallurgy {
	public static final MetalBook BOOK = new MetalBook(
			rows("substances", row -> new Substance(row.get("id"), Substance.Kind.valueOf(row.get("kind").toUpperCase(Locale.ROOT)),
					Integer.parseInt(row.get("melts_at")), row.get("home"),
					row.get("piece"), row.get("mined").equals("yes"), row.get("beside"), color(row))),
			rows("alloys", row -> new Alloy(row.get("id"), Integer.parseInt(row.get("melts_at")), parts(row.get("parts")), color(row))));
	public static final List<Gear> GEAR = rows("gear", Metallurgy::gear);

	/** What plates are made of: some of the metals, and everything gear is made of. */
	public static final List<String> PLATED = Stream.concat(rows("substances", row -> row.get("plate").equals("yes") ? row.get("id") : "").stream(),
			GEAR.stream().map(Gear::id)).filter(id -> !id.isEmpty()).distinct().toList();

	/** What can be drawn into wire. */
	public static final List<String> DRAWN = List.of("iron", "copper");

	/** The six shades of every metal the tables know, from dark to light. */
	public static final Map<String, List<Integer>> SHADES = shades();

	private Metallurgy() {
	}

	private static Gear gear(Map<String, String> row) {
		return new Gear(row.get("id"), Trait.valueOf(row.get("trait").toUpperCase(Locale.ROOT)), row.get("level"),
				new Gear.Tool(Integer.parseInt(row.get("durability")), number(row, "speed"), number(row, "damage"), Integer.parseInt(row.get("enchant"))),
				numbers(row, "axe"), numbers(row, "hoe"), numbers(row, "spear"),
				new Gear.Armor(Integer.parseInt(row.get("armor_durability")), Integer.parseInt(row.get("armor_enchant")), number(row, "toughness"),
						number(row, "knockback")),
				numbers(row, "armor").stream().map(Float::intValue).toList(), row.get("equip_sound"), row.get("piglins_calm").equals("yes"));
	}

	private static float number(Map<String, String> row, String column) {
		return Float.parseFloat(row.get(column));
	}

	private static List<Float> numbers(Map<String, String> row, String column) {
		return Arrays.stream(row.get(column).split(" ")).map(Float::valueOf).toList();
	}

	private static Map<String, Integer> parts(String text) {
		Map<String, Integer> parts = new LinkedHashMap<>();
		for (String part : text.split(" ")) {
			String[] halves = part.split(":");
			parts.put(halves[0], Integer.parseInt(halves[1]));
		}
		return parts;
	}

	private static Map<String, List<Integer>> shades() {
		Map<String, List<Integer>> shades = new HashMap<>();
		for (String table : List.of("substances", "alloys")) {
			rows(table, row -> shades.put(row.get("id"), Arrays.stream(row.get("shades").split(" ")).map(s -> Integer.parseInt(s, 16)).toList()) == null);
		}
		return Map.copyOf(shades);
	}

	/** The fourth of the six shades, which is what most of an ingot has. */
	private static int color(Map<String, String> row) {
		return Integer.parseInt(row.get("shades").split(" ")[3], 16);
	}

	private static <T> List<T> rows(String table, Function<Map<String, String>, T> reader) {
		try (InputStream in = Metallurgy.class.getResourceAsStream("/metallurgy/" + table + ".tsv")) {
			if (in == null) {
				throw new IllegalStateException("no table of " + table);
			}
			List<String[]> lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> !line.isBlank()).map(line -> line.split("\t")).toList();
			String[] names = lines.getFirst();
			return lines.stream().skip(1).map(cells -> {
				Map<String, String> row = new HashMap<>();
				for (int i = 0; i < names.length; i++) {
					row.put(names[i], cells[i]);
				}
				return reader.apply(row);
			}).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
