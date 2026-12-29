package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SmallPetRulesTest {
	@Test
	void aFerretBorrowsOnlyOrdinaryShinyThings() {
		assertTrue(Mischief.wants(new Mischief.Thing(true, false)));
		assertFalse(Mischief.wants(new Mischief.Thing(true, true)));
		assertFalse(Mischief.wants(new Mischief.Thing(false, false)));
	}

	@Test
	void aFerretGetsBoredAndRestsBetweenThefts() {
		assertFalse(Mischief.isBored(100, 99 + Mischief.KEEPS_FOR));
		assertTrue(Mischief.isBored(100, 100 + Mischief.KEEPS_FOR));
		assertTrue(Mischief.nextTime(0, 0) > Mischief.KEEPS_FOR);
	}

	@Test
	void aHedgehogUnrollsSomeTimeAfterTheLastFright() {
		Curl curl = Curl.OPEN.frightened(100).frightened(150);
		assertTrue(curl.isCurled(149 + Curl.STAYS_FOR));
		assertFalse(curl.isCurled(150 + Curl.STAYS_FOR));
	}

	@Test
	void spinesTurnMostOfABlow() {
		assertEquals(4, Curl.hurt(4, false));
		assertTrue(Curl.hurt(4, true) < 2);
	}

	@Test
	void peopleFrightenItByRunningButNeverItsOwner() {
		assertTrue(Curl.isPersonTooClose(3, false, true, false, true));
		assertFalse(Curl.isPersonTooClose(1, true, true, false, true));
		assertFalse(Curl.isPersonTooClose(2, false, false, true, false));
		assertTrue(Curl.isPersonTooClose(2, false, false, false, false));
		assertFalse(Curl.isPersonTooClose(2, false, false, false, true));
	}
}
