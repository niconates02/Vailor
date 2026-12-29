package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * How a building looked when it was last in order. Blocks are kept as the game writes them down.
 *
 * @param area the building with its walls, floor and roof
 * @param sorts every kind of block in it. The first is nothing at all.
 * @param cells which of the sorts stands at each place, by x, then z, then y
 */
public record Blueprint(Box area, List<String> sorts, List<Integer> cells) {
	/** Larger buildings are not kept, so nobody can repair them. */
	public static final int LARGEST = 16384;
	private static final String NOTHING = "";

	public Blueprint {
		sorts = List.copyOf(sorts);
		cells = List.copyOf(cells);
	}

	public static int size(Box area) {
		return area.width() * area.depth() * (area.max().y() - area.min().y() + 1);
	}

	/** @param look the block at a place, or an empty string for one nobody would repair */
	public static Blueprint of(Box area, Function<Spot, String> look) {
		var sorts = new LinkedHashMap<String, Integer>();
		sorts.put(NOTHING, 0);
		var cells = new ArrayList<Integer>(size(area));
		for (int i = 0; i < size(area); i++) {
			cells.add(sorts.computeIfAbsent(look.apply(spot(area, i)), sort -> sorts.size()));
		}
		return new Blueprint(area, List.copyOf(sorts.keySet()), cells);
	}

	private static Spot spot(Box area, int index) {
		int width = area.width(), depth = area.depth();
		return area.min().offset(index % width, index / (width * depth), index / width % depth);
	}

	/** The same building with some places as they are now, because its owner changed them. */
	public Blueprint with(Collection<Spot> changed, Function<Spot, String> look) {
		Map<Spot, String> now = new LinkedHashMap<>();
		changed.stream().filter(area::contains).forEach(spot -> now.put(spot, look.apply(spot)));
		return now.isEmpty() ? this : of(area, spot -> now.containsKey(spot) ? now.get(spot) : at(spot));
	}

	public String at(Spot spot) {
		if (!area.contains(spot)) {
			return NOTHING;
		}
		int index = spot.x() - area.min().x() + area.width() * (spot.z() - area.min().z() + area.depth() * (spot.y() - area.min().y()));
		return sorts.get(cells.get(index));
	}

	/** Where something stood and there is a gap now, the lowest first. */
	public List<Spot> missing(Predicate<Spot> isGap) {
		var missing = new ArrayList<Spot>();
		for (int i = 0; i < cells.size(); i++) {
			if (cells.get(i) != 0) {
				Spot spot = spot(area, i);
				if (isGap.test(spot)) {
					missing.add(spot);
				}
			}
		}
		return missing;
	}
}
