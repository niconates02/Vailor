package com.vailor.wilds.plants.domain;

import static com.vailor.wilds.plants.domain.TumbleweedRoll.LONGEST_ROLL_TICKS;
import static com.vailor.wilds.plants.domain.TumbleweedRoll.MOST_ROLLING_NEARBY;
import static com.vailor.wilds.plants.domain.TumbleweedRoll.STUCK_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.plants.domain.TumbleweedRoll.Next;
import org.junit.jupiter.api.Test;

class TumbleweedRollTest {
	@Test
	void openWindLiftsIt() {
		assertTrue(TumbleweedRoll.lifts(true, false, true, 0));
	}

	@Test
	void shelterRainAndObstaclesHoldIt() {
		assertFalse(TumbleweedRoll.lifts(false, false, true, 0));
		assertFalse(TumbleweedRoll.lifts(true, true, true, 0));
		assertFalse(TumbleweedRoll.lifts(true, false, false, 0));
	}

	@Test
	void onlyAFewRollNearEachOther() {
		assertTrue(TumbleweedRoll.lifts(true, false, true, MOST_ROLLING_NEARBY - 1));
		assertFalse(TumbleweedRoll.lifts(true, false, true, MOST_ROLLING_NEARBY));
	}

	@Test
	void itRollsUntilTiredOrStuck() {
		assertEquals(Next.ROLL, TumbleweedRoll.after(LONGEST_ROLL_TICKS - 1, STUCK_TICKS - 1, false));
		assertEquals(Next.SETTLE, TumbleweedRoll.after(LONGEST_ROLL_TICKS, 0, false));
		assertEquals(Next.SETTLE, TumbleweedRoll.after(1, STUCK_TICKS, false));
	}

	@Test
	void waterDestroysItEvenWhenItWouldSettle() {
		assertEquals(Next.FALL_APART, TumbleweedRoll.after(1, 0, true));
		assertEquals(Next.FALL_APART, TumbleweedRoll.after(LONGEST_ROLL_TICKS, STUCK_TICKS, true));
	}
}
