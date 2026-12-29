package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MoodTest {
	@Test
	void goodMoodsPassAndDoNotAddUp() {
		Mood mood = Mood.ordinary(100).pleased(100, 1000).pleased(150, 200);
		assertTrue(mood.isCheerful(1099));
		assertFalse(mood.isCheerful(1100));
	}

	@Test
	void beingLeftAloneIsNeverHeldAgainstTheOwner() {
		Mood mood = Mood.ordinary(0);
		assertFalse(mood.isReunion(Mood.MISSED_AFTER - 1));
		assertTrue(mood.isReunion(Mood.MISSED_AFTER));
		assertFalse(mood.seesOwner(7000).isReunion(7001));
	}

	@Test
	void ordersGoRound() {
		assertEquals(Order.SIT, Order.FOLLOW.next());
		assertEquals(Order.STAY_HOME, Order.SIT.next());
		assertEquals(Order.FOLLOW, Order.STAY_HOME.next());
	}
}
