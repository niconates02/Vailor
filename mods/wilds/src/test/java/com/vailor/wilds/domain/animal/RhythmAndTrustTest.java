package com.vailor.wilds.domain.animal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.animal.Trust.Answer;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RhythmAndTrustTest {
	private static final int NOON = 6000;
	private static final int MIDNIGHT = 18000;
	private static final UUID ANN = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();
	private final Trust trust = new Trust(new Trust.Rules(6, 2), Map.of());

	@Test
	void nightAnimalsRestByDay() {
		assertFalse(DailyRhythm.BY_NIGHT.isActiveAt(NOON));
		assertTrue(DailyRhythm.BY_NIGHT.isActiveAt(MIDNIGHT));
		assertTrue(DailyRhythm.BY_DAY.isActiveAt(NOON));
		assertFalse(DailyRhythm.BY_DAY.isActiveAt(MIDNIGHT));
		assertTrue(DailyRhythm.ALWAYS.isActiveAt(NOON) && DailyRhythm.ALWAYS.isActiveAt(MIDNIGHT));
	}

	@Test
	void hoursMayWrapPastMidnightAndEveryDayIsAlike() {
		assertTrue(DailyRhythm.DAWN_AND_DUSK.isActiveAt(23999));
		assertTrue(DailyRhythm.DAWN_AND_DUSK.isActiveAt(24000L * 7 + 10));
		assertFalse(DailyRhythm.DAWN_AND_DUSK.isActiveAt(24000L * 7 + NOON));
		assertTrue(DailyRhythm.DAWN_AND_DUSK.isActiveAt(12000));
	}

	@Test
	void trustTakesDaysHoweverMuchFoodIsOffered() {
		int days = 0;
		Answer answer = Answer.WARMED;
		while (answer != Answer.WON) {
			for (int meal = 0; meal < 10 && answer != Answer.WON; meal++) {
				answer = trust.feed(ANN, days);
			}
			days++;
		}
		assertEquals(3, days);
		assertEquals(1, trust.of(ANN));
	}

	@Test
	void theThirdMealOfTheDayIsRefusedAndTomorrowIsNew() {
		assertEquals(Answer.WARMED, trust.feed(ANN, 4));
		assertEquals(Answer.WARMED, trust.feed(ANN, 4));
		assertEquals(Answer.NOT_TODAY, trust.feed(ANN, 4));
		assertEquals(Answer.WARMED, trust.feed(BOB, 4), "each player has their own limit");
		assertEquals(Answer.WARMED, trust.feed(ANN, 5));
		assertEquals(0.5, trust.of(ANN), 1e-9);
	}

	@Test
	void hurtingItLosesEverythingForThatPlayerOnly() {
		trust.feed(ANN, 0);
		trust.feed(BOB, 0);
		trust.betray(ANN);
		assertEquals(0, trust.of(ANN));
		assertTrue(trust.of(BOB) > 0);
	}

	@Test
	void whatWasRememberedCarriesOn() {
		trust.feed(ANN, 3);
		trust.feed(ANN, 3);
		Trust loaded = new Trust(new Trust.Rules(6, 2), trust.standings());
		assertEquals(trust.of(ANN), loaded.of(ANN));
		assertEquals(Answer.NOT_TODAY, loaded.feed(ANN, 3));
	}
}
