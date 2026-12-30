package com.vailor.stonewake.domain.clay;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Ground with a fence around it. */
public final class Pen {
	/** Whoever gets so far, or has so much ground, is not penned. */
	private static final int FAR = 16;
	private static final int MUCH = 1000;

	/** The ground around. */
	@FunctionalInterface
	public interface Ground {
		int BLOCKED = Integer.MIN_VALUE;

		/** The height of the feet after one step from a place to the next column, or {@link #BLOCKED}. */
		int step(int x, int y, int z, int nextX, int nextZ);
	}

	private record Place(int x, int y, int z) {
	}

	private record Column(int x, int z) {
	}

	private final Set<Column> columns = new HashSet<>();

	private Pen() {
	}

	/** The pen a place lies in, or null if one gets away from there. */
	public static @Nullable Pen around(int x, int y, int z, Ground ground) {
		Set<Place> inside = walk(x, y, z, ground);
		if (inside == null) {
			return null;
		}
		Pen pen = new Pen();
		inside.forEach(place -> pen.columns.add(new Column(place.x, place.z)));
		return pen;
	}

	public boolean has(int x, int z) {
		return columns.contains(new Column(x, z));
	}

	/** Whether an animal at that place is shut in. */
	public static boolean isPenned(int x, int y, int z, Ground ground) {
		return walk(x, y, z, ground) != null;
	}

	/** Goes everywhere an animal could, in thought. @return all of it, or null if there is no end to it */
	private static @Nullable Set<Place> walk(int x, int y, int z, Ground ground) {
		var open = new ArrayDeque<Place>();
		Set<Place> seen = new HashSet<>();
		Place start = new Place(x, y, z);
		open.add(start);
		seen.add(start);
		while (!open.isEmpty()) {
			Place at = open.remove();
			if (Math.max(Math.abs(at.x - x), Math.abs(at.z - z)) >= FAR || seen.size() >= MUCH) {
				return null;
			}
			for (int side = 0; side < 4; side++) {
				int nextX = at.x + (side == 0 ? 1 : side == 1 ? -1 : 0), nextZ = at.z + (side == 2 ? 1 : side == 3 ? -1 : 0);
				int height = ground.step(at.x, at.y, at.z, nextX, nextZ);
				if (height != Ground.BLOCKED) {
					Place next = new Place(nextX, height, nextZ);
					if (seen.add(next)) {
						open.add(next);
					}
				}
			}
		}
		return seen;
	}
}
