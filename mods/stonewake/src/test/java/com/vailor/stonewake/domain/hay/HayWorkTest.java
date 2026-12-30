package com.vailor.stonewake.domain.hay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HayWorkTest {
	private static final UUID ONE = new UUID(0, 1), OTHER = new UUID(0, 2);

	@Test
	void aBundleGrowsFromNothingToThree() {
		assertEquals(List.of(0, 1, 1, 1, 2, 2, 2, 3, 3, 3), java.util.stream.IntStream.rangeClosed(0, 9).mapToObj(Bundle::size).toList());
	}

	@Test
	void itIsPutAwayWhenHeavyOrWhenNothingElseIsToBeCut() {
		assertFalse(Bundle.isDue(0, false));
		assertFalse(Bundle.isDue(5, true));
		assertTrue(Bundle.isDue(6, true));
		assertTrue(Bundle.isDue(1, false));
	}

	@Test
	void aPlaceBelongsToWhoeverIsFirstUntilItIsGivenBackOrForgotten() {
		var claims = new Claims<String>();
		assertTrue(claims.take("wheat", ONE, 0));
		assertTrue(claims.take("wheat", ONE, 10));
		assertFalse(claims.take("wheat", OTHER, 10));
		claims.giveBack("wheat", OTHER);
		assertFalse(claims.isOpen("wheat", OTHER, 10));
		claims.giveBack("wheat", ONE);
		assertTrue(claims.take("wheat", OTHER, 10));
		assertFalse(claims.isOpen("wheat", ONE, 409));
		assertTrue(claims.isOpen("wheat", ONE, 410));
	}

	@Test
	void aSweepSeesEveryColumnOnce() {
		var sweep = new Sweep(16);
		var seen = new HashSet<List<Integer>>();
		int steps = 0;
		for (; !sweep.isDone(); sweep.advance()) {
			seen.add(List.of(sweep.x(), sweep.z()));
			steps++;
		}
		assertEquals(33 * 33, steps);
		assertEquals(steps, seen.size());
		assertTrue(seen.contains(List.of(-16, -16)) && seen.contains(List.of(16, 16)) && seen.contains(List.of(0, 0)));
		sweep.restart();
		assertFalse(sweep.isDone());
	}

	@Test
	void itWorksFromSunriseToSunsetOnEveryDay() {
		for (long day : new long[] {0, 24000, 240000}) {
			assertTrue(WorkingHours.isWorkTime(day));
			assertTrue(WorkingHours.isWorkTime(day + 12499));
			assertFalse(WorkingHours.isWorkTime(day + 12500));
			assertFalse(WorkingHours.isWorkTime(day + 23499));
			assertTrue(WorkingHours.isWorkTime(day + 23500));
		}
	}
}
