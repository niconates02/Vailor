package com.vailor.kingdom.domain.style;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.style.Look.Shape;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * What a visitor would notice about a building.
 *
 * @param corners upright rows of blocks where two outer walls meet, counted block by block
 * @param framedCorners those that are posts, or of another material than the walls
 * @param walls blocks of the outer walls, windows included
 * @param posts those that are logs or pillars
 * @param wallMaterials the share of each material in the walls, without windows
 * @param roof blocks of the roof, one for each block of ground
 * @param slopes those that are stairs or slabs
 * @param ownRoof whether the roof is mostly of a material the walls are not
 * @param windowSides on how many of the four sides there are windows
 * @param footing whether the lowest course is stone, or of another material than what stands on it
 * @param sorts how many different things furnish it
 * @param light how bright the floor is at night, 0 to 15
 */
public record Facts(int corners, int framedCorners, int walls, int posts, Map<String, Double> wallMaterials, int roof, int slopes, boolean ownRoof, int windows,
		int windowSides, boolean footing, int floor, int sorts, double light) {
	/** How far over the highest room its roof is looked for. */
	private static final int HIGHEST_ATTIC = 12;
	private static final int[][] ROUND = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

	public Facts {
		wallMaterials = Map.copyOf(wallMaterials);
	}

	/**
	 * Looks at what touches the space inside and at what lies over it: at most six blocks for each block of space, and twelve for each of ground.
	 *
	 * @param space every open block of the building
	 * @param looks null for what is no part of the building itself, such as air, doors and furniture
	 */
	public static Facts of(Collection<Spot> space, Function<Spot, @Nullable Look> looks, int floor, int sorts, double light) {
		Set<Spot> inside = space instanceof Set<Spot> set ? set : new HashSet<>(space);
		var walls = new HashMap<Spot, Look>();
		var corners = new HashMap<Spot, Look>();
		var roof = new ArrayList<Look>();
		var highest = new HashMap<Column, Spot>();
		var sides = new HashSet<Integer>();
		for (Spot spot : inside) {
			highest.merge(new Column(spot.x(), spot.z()), spot, (one, other) -> one.y() > other.y() ? one : other);
			var walled = new boolean[ROUND.length];
			for (int side = 0; side < ROUND.length; side++) {
				Spot beside = spot.offset(ROUND[side][0], 0, ROUND[side][1]);
				// A beam across the room is not an outer wall.
				if (inside.contains(beside) || inside.contains(beside.offset(ROUND[side][0], 0, ROUND[side][1]))) {
					continue;
				}
				Look look = walls.containsKey(beside) ? walls.get(beside) : looks.apply(beside);
				if (look == null) {
					continue;
				}
				if (look.shape() == Shape.SLOPE) {
					// The eaves of a roof that comes down past the ceiling.
					continue;
				}
				walls.put(beside, look);
				walled[side] = true;
				if (look.shape() == Shape.WINDOW) {
					sides.add(side);
				}
			}
			for (int side = 0; side < ROUND.length; side++) {
				int next = (side + 1) % ROUND.length;
				if (walled[side] && walled[next]) {
					add(corners, spot.offset(ROUND[side][0] + ROUND[next][0], 0, ROUND[side][1] + ROUND[next][1]), looks);
				}
			}
		}
		highest.values().stream().map(top -> roofOver(top, looks)).filter(Objects::nonNull).forEach(roof::add);
		Map<String, Long> materials = materials(walls.values());
		String main = most(materials);
		long solid = Math.max(1, materials.values().stream().mapToLong(Long::longValue).sum());
		return new Facts(corners.size(), (int) corners.values().stream().filter(look -> look.shape() == Shape.POST || !look.material().equals(main)).count(), walls.size(),
				count(walls.values(), Shape.POST), materials.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> (double) entry.getValue() / solid)),
				roof.size(), count(roof, Shape.SLOPE), materials.getOrDefault(most(materials(roof)), 0L) < solid * 0.2, count(walls.values(), Shape.WINDOW),
				sides.size(), hasFooting(walls), floor, sorts, light);
	}

	private record Column(int x, int z) {
	}

	/** The topmost block over a room, which need not be its ceiling: an attic nobody can enter has a roof too. */
	private static @Nullable Look roofOver(Spot top, Function<Spot, @Nullable Look> looks) {
		Look roof = null;
		for (int up = 1; up <= HIGHEST_ATTIC; up++) {
			Look look = looks.apply(top.offset(0, up, 0));
			roof = look == null ? roof : look;
		}
		return roof;
	}

	private static void add(Map<Spot, Look> to, Spot spot, Function<Spot, @Nullable Look> looks) {
		if (!to.containsKey(spot)) {
			Look look = looks.apply(spot);
			if (look != null) {
				to.put(spot, look);
			}
		}
	}

	private static int count(Collection<Look> looks, Shape shape) {
		return (int) looks.stream().filter(look -> look.shape() == shape).count();
	}

	private static Map<String, Long> materials(Collection<Look> looks) {
		return looks.stream().filter(look -> look.shape() != Shape.WINDOW).collect(Collectors.groupingBy(Look::material, Collectors.counting()));
	}

	/** The commonest material. Of two as common, always the same one. */
	private static String most(Map<String, Long> materials) {
		return materials.entrySet().stream().max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse("");
	}

	private static boolean hasFooting(Map<Spot, Look> walls) {
		int lowest = walls.keySet().stream().min(Comparator.comparingInt(Spot::y)).map(Spot::y).orElse(0);
		var course = walls.entrySet().stream().filter(entry -> entry.getKey().y() == lowest && entry.getValue().shape() != Shape.POST).map(Map.Entry::getValue).toList();
		var upper = walls.entrySet().stream().filter(entry -> entry.getKey().y() > lowest && entry.getValue().shape() != Shape.POST).map(Map.Entry::getValue).toList();
		if (course.isEmpty()) {
			return false;
		}
		return course.stream().filter(Look::stone).count() * 2 >= course.size() || !upper.isEmpty() && !most(materials(course)).equals(most(materials(upper)));
	}
}
