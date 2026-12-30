package com.vailor.stonewake.domain.amethyst;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The way somebody came, for a train that floats along behind them. */
public final class Trail {
	public static final int PLACES = 7;
	private static final int STEPS_APART = 2;

	public record Step(double x, double y, double z) {
		double to(Step other) {
			return Math.sqrt((x - other.x) * (x - other.x) + (y - other.y) * (y - other.y) + (z - other.z) * (z - other.z));
		}
	}

	private static final double A_STEP = 1;
	/** Farther than anybody walks in one go: it was put down somewhere else, and the way there is none. */
	private static final double A_LEAP = 6;

	private final Deque<Step> steps = new ArrayDeque<>();

	/** Where they are now. */
	public void goOn(Step now) {
		if (!steps.isEmpty() && now.to(steps.getFirst()) > A_LEAP) {
			steps.clear();
		}
		if (steps.isEmpty() || now.to(steps.getFirst()) >= A_STEP) {
			steps.addFirst(now);
			if (steps.size() > PLACES * STEPS_APART + 1) {
				steps.removeLast();
			}
		}
	}

	/** Where the one in this place belongs, 0 being the first behind them. With no way behind them yet, the last stay where it begins. */
	public Step place(int place) {
		List<Step> all = new ArrayList<>(steps);
		return all.get(Math.min((place + 1) * STEPS_APART, all.size() - 1));
	}
}
