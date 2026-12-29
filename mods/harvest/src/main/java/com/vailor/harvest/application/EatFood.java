package com.vailor.harvest.application;

import com.vailor.harvest.domain.MealHistory;

public final class EatFood {
	private EatFood() {
	}

	/**
	 * Every food counts towards variety, but only some foods grow dull.
	 *
	 * @return the percentage of the food's full benefit this helping gives
	 */
	public static int eat(Diner diner, String food, boolean growsDull) {
		MealHistory history = diner.mealHistory();
		diner.remember(history.afterEating(food));
		return growsDull ? history.benefitPercent(food) : 100;
	}
}
