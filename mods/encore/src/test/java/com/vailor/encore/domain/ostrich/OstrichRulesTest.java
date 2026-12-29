package com.vailor.encore.domain.ostrich;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.ostrich.Trust.Answer;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OstrichRulesTest {
	private static final UUID ANN = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();
	private final Nerves nerves = new Nerves();
	private final Trust trust = new Trust(new Trust.Rules(5, 2), Map.of());

	@Test
	void itWarnsBeforeItBucksAndCalmsDownAway() {
		int ticks = 1;
		while (!nerves.tick(true)) {
			assertTrue(ticks <= Nerves.HOLDS_FOR / 10 || nerves.isUneasy());
			ticks++;
		}
		assertEquals(Nerves.HOLDS_FOR, ticks);
		assertFalse(nerves.isUneasy());
		for (int i = 0; i < Nerves.HOLDS_FOR - 1; i++) {
			assertFalse(nerves.tick(true));
		}
		for (int i = 0; i < Nerves.HOLDS_FOR * 2; i++) {
			nerves.tick(false);
		}
		assertFalse(nerves.isUneasy());
	}

	@Test
	void oneBlowDoesNotUnseatARiderButThreeDo() {
		assertFalse(nerves.pain());
		assertFalse(nerves.pain());
		assertTrue(nerves.pain());
	}

	@Test
	void trustTakesThreeDaysHoweverMuchFoodIsOffered() {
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
	void eachPlayerHasTheirOwnLimitAndTheirOwnBlame() {
		trust.feed(ANN, 4);
		trust.feed(ANN, 4);
		assertEquals(Answer.NOT_TODAY, trust.feed(ANN, 4));
		assertEquals(Answer.WARMED, trust.feed(BOB, 4));
		trust.betray(ANN);
		assertEquals(0, trust.of(ANN));
		assertTrue(trust.of(BOB) > 0);
	}

	@Test
	void whatWasRememberedCarriesOn() {
		trust.feed(ANN, 3);
		trust.feed(ANN, 3);
		Trust loaded = new Trust(new Trust.Rules(5, 2), trust.standings());
		assertEquals(trust.of(ANN), loaded.of(ANN));
		assertEquals(Answer.NOT_TODAY, loaded.feed(ANN, 3));
	}
}
