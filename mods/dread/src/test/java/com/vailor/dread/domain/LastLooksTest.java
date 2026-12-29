package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LastLooksTest {
	private final LastLooks<String> looks = new LastLooks<>();

	@Test
	void aLookOutlastsItselfLongEnoughToTurnRound() {
		looks.looked("semblant", 100);
		assertTrue(looks.wasLooking("semblant", 100));
		assertTrue(looks.wasLooking("semblant", 100 + LastLooks.REMEMBERED_FOR));
		assertFalse(looks.wasLooking("semblant", 101 + LastLooks.REMEMBERED_FOR));
	}

	@Test
	void whoNeverLookedIsNotShown() {
		looks.looked("semblant", 100);
		assertFalse(looks.wasLooking("cow", 100));
	}

	@Test
	void lookingAgainStartsTheTimeAnew() {
		looks.looked("tarrier", 0);
		looks.looked("tarrier", 50);
		looks.forgetOld(100);
		assertTrue(looks.wasLooking("tarrier", 100));
	}

	@Test
	void loweringTheLensForgetsEveryone() {
		looks.looked("tarrier", 0);
		looks.clear();
		assertFalse(looks.wasLooking("tarrier", 0));
	}
}
