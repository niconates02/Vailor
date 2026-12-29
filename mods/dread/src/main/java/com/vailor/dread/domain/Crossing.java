package com.vailor.dread.domain;

import java.util.List;

/** Whether somebody stepped through a line of walkers, seen from above. */
public final class Crossing {
	private Crossing() {
	}

	/**
	 * @param line   the walkers, one after the other
	 * @param height how far above or below the line still counts
	 */
	public static boolean crosses(Spot before, Spot after, List<Spot> line, double height) {
		for (int i = 1; i < line.size(); i++) {
			Spot one = line.get(i - 1);
			Spot other = line.get(i);
			if (Math.abs(after.y() - (one.y() + other.y()) / 2) <= height && side(one, other, before) != side(one, other, after)
					&& side(before, after, one) != side(before, after, other)) {
				return true;
			}
		}
		return false;
	}

	private static boolean side(Spot from, Spot to, Spot of) {
		return (to.x() - from.x()) * (of.z() - from.z()) - (to.z() - from.z()) * (of.x() - from.x()) > 0;
	}
}
