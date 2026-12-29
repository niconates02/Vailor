package com.vailor.kingdom.domain.style;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.style.Look.Shape;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** A place built from the setblock and fill lines of a list of commands, without the game. Blocks are told apart by their names. */
final class BuiltTown {
	private static final Pattern FILL = Pattern.compile("fill (-?\\d+) (-?\\d+) (-?\\d+) (-?\\d+) (-?\\d+) (-?\\d+) \\S+?:(\\S+)( hollow)?");
	private static final Pattern SET = Pattern.compile("setblock (-?\\d+) (-?\\d+) (-?\\d+) \\S+?:(\\S+)");
	private static final Pattern CHARTER = Pattern.compile("realm charter (-?\\d+) (-?\\d+) (-?\\d+) (\\w+)");
	private static final Pattern OPEN = Pattern.compile(
			"air|.*(torch|ladder|charter|carpet|banner|water|short_grass|fern|poppy|cornflower|daisy|dandelion|azure_bluet|allium|wheat|button|shutter|flower_box|bracket)");
	private static final Pattern FURNISHING = Pattern.compile(
			".*(lantern|candle|potted.*|campfire|bookshelf|decorated_pot|bell|jukebox|barrel|chest|crafting_table|anvil|furnace|smoker|smithing_table|loom|stonecutter|grindstone"
					+ "|cartography_table|composter|cauldron|carpet|banner)");
	private static final int MOST = 4096;

	private final Map<Spot, String> blocks = new HashMap<>();
	private final Map<String, Spot> charters = new HashMap<>();

	static BuiltTown of(List<String> commands) {
		var town = new BuiltTown();
		commands.forEach(town::run);
		return town;
	}

	static BuiltTown read(String file) {
		try {
			return of(Files.readAllLines(Path.of(file)));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	Map<String, Spot> charters() {
		return charters;
	}

	private void run(String line) {
		Matcher fill = FILL.matcher(line), set = SET.matcher(line), charter = CHARTER.matcher(line);
		if (fill.matches()) {
			int[] n = new int[6];
			for (int i = 0; i < 6; i++) {
				n[i] = Integer.parseInt(fill.group(i + 1));
			}
			for (int x = n[0]; x <= n[3]; x++) {
				for (int y = n[1]; y <= n[4]; y++) {
					for (int z = n[2]; z <= n[5]; z++) {
						boolean inner = x > n[0] && x < n[3] && y > n[1] && y < n[4] && z > n[2] && z < n[5];
						blocks.put(new Spot(x, y, z), fill.group(8) != null && inner ? "air" : name(fill.group(7)));
					}
				}
			}
		} else if (set.matches()) {
			blocks.put(spot(set), name(set.group(4)));
		} else if (charter.matches()) {
			String kind = charter.group(4);
			charters.put(charters.containsKey(kind) ? "second " + kind : kind, spot(charter));
		}
	}

	private static Spot spot(Matcher at) {
		return new Spot(Integer.parseInt(at.group(1)), Integer.parseInt(at.group(2)), Integer.parseInt(at.group(3)));
	}

	private static String name(String state) {
		return state.replaceAll("\\[.*", "");
	}

	private String at(Spot spot) {
		return blocks.getOrDefault(spot, spot.y() < -60 ? "grass_block" : "air");
	}

	Facts facts(Spot charter) {
		var space = new HashSet<Spot>();
		var sorts = new HashSet<String>();
		var next = new ArrayDeque<Spot>(List.of(charter));
		var seen = new HashSet<Spot>(next);
		while (!next.isEmpty()) {
			Spot spot = next.remove();
			String name = at(spot);
			if (FURNISHING.matcher(name).matches()) {
				sorts.add(name);
			}
			if (!OPEN.matcher(name).matches()) {
				continue;
			}
			space.add(spot);
			if (space.size() > MOST) {
				throw new IllegalStateException("the room by " + charter + " is open");
			}
			around(spot).stream().filter(seen::add).forEach(next::add);
		}
		Map<Spot, Integer> light = light(space);
		List<Spot> floor = space.stream().filter(spot -> !OPEN.matcher(at(spot.below())).matches() && space.contains(spot.above())).toList();
		return Facts.of(space, this::look, floor.size(), sorts.size(), floor.stream().mapToInt(spot -> light.getOrDefault(spot, 0)).average().orElse(0));
	}

	private static List<Spot> around(Spot spot) {
		return List.of(spot.above(), spot.below(), spot.offset(1, 0, 0), spot.offset(-1, 0, 0), spot.offset(0, 0, 1), spot.offset(0, 0, -1));
	}

	private Map<Spot, Integer> light(Set<Spot> space) {
		var light = new HashMap<Spot, Integer>();
		var next = new ArrayDeque<Spot>();
		var edge = new HashSet<>(space);
		space.forEach(spot -> edge.addAll(around(spot)));
		for (Spot spot : edge) {
			String name = at(spot);
			int shines = name.endsWith("lantern") || name.equals("campfire") || name.equals("glowstone") ? 15 : name.endsWith("torch") ? 14 : 0;
			if (shines > 0) {
				light.put(spot, shines);
				next.add(spot);
			}
		}
		while (!next.isEmpty()) {
			Spot spot = next.remove();
			for (Spot beside : around(spot)) {
				if (space.contains(beside) && light.getOrDefault(beside, 0) < light.get(spot) - 1) {
					light.put(beside, light.get(spot) - 1);
					next.add(beside);
				}
			}
		}
		return light;
	}

	private @Nullable Look look(Spot spot) {
		String name = at(spot);
		if (OPEN.matcher(name).matches() || FURNISHING.matcher(name).matches() || name.matches(".*(door|bed|cake|fence|gate|leaves)")) {
			return null;
		}
		Shape shape = name.matches(".*(glass|pane|bars)") ? Shape.WINDOW : name.matches(".*_(log|wood|pillar)|.*_block_pillar") ? Shape.POST
				: name.matches(".*_(stairs|slab)") ? Shape.SLOPE : Shape.PLAIN;
		return new Look(Look.materialOf(name), shape, name.matches(".*(stone|brick|andesite|concrete|terracotta).*"));
	}
}
