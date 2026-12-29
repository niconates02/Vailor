package com.vailor.wilds.plants.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WindTest {
	@Test
	void theWindHasTheSameStrengthEveryDay() {
		for (long day : new long[] {0, 1, 7, 365, 1_000_000}) {
			Wind wind = Wind.onDay(day);
			assertEquals(1, Math.hypot(wind.x(), wind.z()), 1e-6, "day " + day);
		}
	}

	@Test
	void theWindKeepsItsDirectionAllDay() {
		assertEquals(Wind.onDay(12), Wind.onDay(12));
	}

	@Test
	void theNextDayBlowsClearlyAnotherWay() {
		for (long day = 0; day < 50; day++) {
			Wind today = Wind.onDay(day);
			Wind tomorrow = Wind.onDay(day + 1);
			assertTrue(today.x() * tomorrow.x() + today.z() * tomorrow.z() < 0.5, "day " + day);
		}
	}
}
