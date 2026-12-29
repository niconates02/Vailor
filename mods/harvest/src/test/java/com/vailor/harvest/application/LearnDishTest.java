package com.vailor.harvest.application;

import static org.junit.jupiter.api.Assertions.*;

import com.vailor.harvest.domain.cooking.Cookbook;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LearnDishTest {
	private static final class Pupil implements Cook {
		private Cookbook book = Cookbook.EMPTY;

		@Override
		public Cookbook cookbook() {
			return book;
		}

		@Override
		public void remember(Cookbook cookbook) {
			book = cookbook;
		}
	}

	@Test
	void aDishIsLearnedOnceAndOnlyFromTheMenu() {
		Pupil cook = new Pupil();
		assertTrue(LearnDish.learn(cook, "tomato_soup"));
		assertFalse(LearnDish.learn(cook, "tomato_soup"));
		assertFalse(LearnDish.learn(cook, "flour"));
		assertTrue(LearnDish.learn(cook, "apple_pie"));
		assertEquals(Set.of("tomato_soup", "apple_pie"), cook.book.known());
	}

	@Test
	void dishesFromAnOlderVersionAreKept() {
		Cookbook old = new Cookbook(Set.of("retired_dish")).with("tomato_soup");
		assertTrue(old.knows("retired_dish"));
	}
}
