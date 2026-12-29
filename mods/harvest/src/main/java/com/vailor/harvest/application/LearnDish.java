package com.vailor.harvest.application;

import com.vailor.harvest.domain.cooking.Cookbook;
import com.vailor.harvest.domain.cooking.Menu;

public final class LearnDish {
	private LearnDish() {
	}

	/** @return true the first time this cook makes or tastes the dish. Things not on the menu teach nothing. */
	public static boolean learn(Cook cook, String dish) {
		Cookbook book = cook.cookbook();
		if (book.knows(dish) || Menu.find(dish).isEmpty()) {
			return false;
		}
		cook.remember(book.with(dish));
		return true;
	}
}
