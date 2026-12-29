package com.vailor.kingdom.domain.work;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * How a quarry is dug: one layer after another, leaving a stair along the edge so that the way out
 * is never lost.
 *
 * @param plot the ground to dig, stakes excluded; its lowest height does not matter
 * @param top the height of the uppermost layer
 */
public record Quarry(Box plot, int top) {
	/** The deepest a quarry goes. */
	public static final int DEEPEST = 24;
	/** A light every so many steps leaves no dark corner. */
	private static final int STEPS_PER_LIGHT = 6;
	private static final int FIRST_LIGHT = 2;

	/** @return the ground inside the stakes, or null if there is no room between them */
	public static @Nullable Quarry inside(Box stakes, int top) {
		return stakes.width() < 5 || stakes.depth() < 5 ? null
				: new Quarry(new Box(stakes.min().offset(1, 0, 1), stakes.max().offset(-1, 0, -1)), top);
	}

	/** The number of layers that can be reached by a stair around the edge once. */
	public int layers() {
		return Math.min(DEEPEST, ring());
	}

	private int ring() {
		return 2 * (plot.width() + plot.depth()) - 4;
	}

	/** Whether a block is a step of the stair, or holds one up. The step at place {@code n} along the edge is {@code n} layers down. */
	public boolean isStair(Spot spot) {
		int place = alongEdge(spot.x() - plot.min().x(), spot.z() - plot.min().z());
		return place >= 0 && top - spot.y() >= place;
	}

	/** How far along the edge a column stands, counted from the lowest corner, or -1 if it is not on the edge. */
	private int alongEdge(int x, int z) {
		int right = plot.width() - 1, far = plot.depth() - 1;
		if (z == 0) {
			return x;
		}
		if (x == right) {
			return right + z;
		}
		if (z == far) {
			return right + far + (right - x);
		}
		return x == 0 ? 2 * right + far + (far - z) : -1;
	}

	/** Where torches stand: on steps of the stair, which nobody digs away. The highest come first. */
	public List<Spot> lights() {
		var lights = new ArrayList<Spot>();
		for (int x = plot.min().x(); x <= plot.max().x(); x++) {
			for (int z = plot.min().z(); z <= plot.max().z(); z++) {
				int place = alongEdge(x - plot.min().x(), z - plot.min().z());
				if (place % STEPS_PER_LIGHT == FIRST_LIGHT && place < layers()) {
					lights.add(new Spot(x, top - place + 1, z));
				}
			}
		}
		lights.sort(Comparator.comparingInt(Spot::y).reversed());
		return lights;
	}

	/** Everything left to dig in the uppermost layer that has any, or nothing when the quarry is done. */
	public List<Spot> next(Predicate<Spot> canDig) {
		for (int layer = 0; layer < layers(); layer++) {
			var left = new ArrayList<Spot>();
			for (int x = plot.min().x(); x <= plot.max().x(); x++) {
				for (int z = plot.min().z(); z <= plot.max().z(); z++) {
					Spot spot = new Spot(x, top - layer, z);
					if (!isStair(spot) && canDig.test(spot)) {
						left.add(spot);
					}
				}
			}
			if (!left.isEmpty()) {
				return left;
			}
		}
		return List.of();
	}
}
