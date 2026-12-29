package com.vailor.kingdom.domain.person;

import java.util.Map;
import java.util.TreeMap;

/** How good someone has become at each kind of work, from 0 to 1. Slower the better they are. */
public final class Skills {
	/** Ticks of work to get halfway to mastery: about eight working days. */
	private static final double HALFWAY = 8 * 11000;

	private final Map<String, Double> levels = new TreeMap<>();

	public Skills() {
	}

	public Skills(Map<String, Double> saved) {
		saved.forEach((post, level) -> levels.put(post, Math.clamp(level, 0, 1)));
	}

	public double at(String post) {
		return levels.getOrDefault(post, 0.0);
	}

	public void practise(String post, double ticks, Temper temper) {
		double left = (1 - at(post)) * Math.pow(0.5, ticks * temper.learning() / HALFWAY);
		levels.put(post, 1 - left);
	}

	public Map<String, Double> all() {
		return Map.copyOf(levels);
	}
}
