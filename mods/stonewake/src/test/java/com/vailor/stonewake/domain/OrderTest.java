package com.vailor.stonewake.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OrderTest {
	@Test
	void clicksGoRoundInACircle() {
		assertEquals(Order.HOME, Order.FOLLOW.next());
		assertEquals(Order.REST, Order.HOME.next());
		assertEquals(Order.FOLLOW, Order.REST.next());
	}

	@Test
	void savedNamesComeBackAndUnknownOnesMeanHome() {
		for (Order order : Order.values()) {
			assertEquals(order, Order.byName(order.name()));
		}
		assertEquals(Order.HOME, Order.byName(""));
		assertEquals(Order.HOME, Order.byName("dance"));
	}

	@Test
	void fivePiecesMendAGolemAndNoneIsWastedOnAWholeOne() {
		float health = 0.5F;
		for (int i = 0; i < 5; i++) {
			health = Mending.after(health, 50, 5);
		}
		assertEquals(50, health);
		assertEquals(50, Mending.after(50, 50, 5));
		assertEquals(50, Mending.after(49.9F, 50, 5));
		assertEquals(21, Mending.after(1, 80, 4));
	}
}
