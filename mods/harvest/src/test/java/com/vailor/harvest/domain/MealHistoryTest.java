package com.vailor.harvest.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class MealHistoryTest {
	@Test
	void eachRepeatGivesLessDownToAFloor() {
		MealHistory history = MealHistory.EMPTY;
		int[] benefit = new int[8];
		for (int i = 0; i < benefit.length; i++) {
			benefit[i] = history.benefitPercent("stew");
			history = history.afterEating("stew");
		}
		assertArrayEquals(new int[] {100, 90, 70, 50, 35, 25, 25, 25}, benefit);
	}

	@Test
	void otherFoodsRestoreTheBenefitStepByStep() {
		MealHistory history = new MealHistory(Collections.nCopies(5, "stew"));
		int[] expected = {35, 50, 70, 90, 100};
		for (int i = 0; i < expected.length; i++) {
			history = history.afterEating("other" + i);
			assertEquals(expected[i], history.benefitPercent("stew"));
		}
	}

	@Test
	void oneMealDoesNotDullAnother() {
		assertEquals(100, new MealHistory(Collections.nCopies(5, "stew")).benefitPercent("pie"));
	}

	@Test
	void anOverlongSavedHistoryKeepsTheNewest() {
		assertEquals(List.of("c", "d", "e", "f", "g"),
				new MealHistory(List.of("a", "b", "c", "d", "e", "f", "g")).recent());
	}

	@Test
	void nourishmentScalesButNeverToNothing() {
		assertEquals(new Nourishment(5, 8f), new Nourishment(10, 16f).atPercent(50));
		assertEquals(1, new Nourishment(1, 1f).atPercent(25).hunger());
		assertEquals(0, new Nourishment(0, 1f).atPercent(25).hunger());
	}
}
