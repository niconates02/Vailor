package com.vailor.wilds.domain.river;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * How a beaver family builds: from the middle outwards and then up, until there is a round mound of sticks.
 * Every cell is a block's place, filled in quarters.
 */
public final class Lodge {
	/** Layers that fill a block. */
	public static final int FULL = 4;
	/** Layers that one mouthful of sticks makes. */
	public static final int A_LOAD = 2;
	/** What {@code next} is told of a place where nothing can be built. */
	public static final int BLOCKED = -1;
	/** Every place it may fill, in the order in which it does. */
	public static final List<Cell> PLAN = plan();

	/** A place seen from the middle of the bottom layer, and the layers that belong there. */
	public record Cell(int x, int y, int z, int layers) {
	}

	private Lodge() {
	}

	private static List<Cell> plan() {
		int[][] sides = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
		int[][] corners = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
		List<Cell> plan = new ArrayList<>();
		plan.add(new Cell(0, 0, 0, FULL));
		for (int[] side : sides) {
			plan.add(new Cell(side[0], 0, side[1], FULL));
		}
		for (int[] corner : corners) {
			plan.add(new Cell(corner[0], 0, corner[1], 2));
		}
		plan.add(new Cell(0, 1, 0, 3));
		for (int[] side : sides) {
			plan.add(new Cell(side[0], 1, side[1], 1));
		}
		return List.copyOf(plan);
	}

	/**
	 * Where the next sticks go, or nothing once it is finished.
	 *
	 * @param built layers there now, or {@link #BLOCKED}
	 */
	public static Optional<Cell> next(ToIntFunction<Cell> built) {
		return PLAN.stream().filter(cell -> {
			int now = built.applyAsInt(cell);
			return now != BLOCKED && now < cell.layers();
		}).findFirst();
	}
}
