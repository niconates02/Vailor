package com.vailor.harvest.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The last few foods one person ate, oldest first. Immutable. */
public record MealHistory(List<String> recent) {
	public static final int REMEMBERED = 5;
	public static final MealHistory EMPTY = new MealHistory(List.of());
	/** Benefit by how many of the remembered foods were this same meal. */
	private static final int[] PERCENT_BY_REPEATS = {100, 90, 70, 50, 35, 25};

	public MealHistory {
		recent = List.copyOf(recent.subList(Math.max(0, recent.size() - REMEMBERED), recent.size()));
	}

	/** How much of its full benefit this meal would give if eaten now. */
	public int benefitPercent(String meal) {
		return PERCENT_BY_REPEATS[Collections.frequency(recent, meal)];
	}

	public MealHistory afterEating(String food) {
		List<String> next = new ArrayList<>(recent);
		next.add(food);
		return new MealHistory(next);
	}
}
