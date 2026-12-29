package com.vailor.harvest.application;

import com.vailor.harvest.domain.MealHistory;

/** Someone who eats and remembers it. */
public interface Diner {
	MealHistory mealHistory();

	void remember(MealHistory history);
}
