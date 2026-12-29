package com.vailor.household.domain.chore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PortionTest {
	@Test
	void whatIsToStayStays() {
		assertEquals(10, Portion.toTake(30, 20, 64));
		assertEquals(5, Portion.toTake(30, 20, 5));
		assertEquals(0, Portion.toTake(20, 20, 64));
		assertEquals(0, Portion.toTake(3, 20, 64));
	}

	@Test
	void noMoreIsBroughtThanWanted() {
		assertEquals(64, Portion.toBring(500, 0, 64));
		assertEquals(4, Portion.toBring(60, 64, 64));
		assertEquals(0, Portion.toBring(64, 64, 64));
		assertEquals(0, Portion.toBring(90, 64, 64));
	}

	@Test
	void aFilterLetsWhatItNamesOrAllBut() {
		assertTrue(Filter.ANYTHING.lets("a"));
		assertTrue(Filter.ANYTHING.turned().lets("a"));
		var only = Filter.ANYTHING.with("a").with("b").with("a");
		assertEquals(List.of("a", "b"), only.items());
		assertTrue(only.lets("a") && only.names("a"));
		assertFalse(only.lets("c"));
		var but = only.turned();
		assertFalse(but.lets("a") || but.names("a"));
		assertTrue(but.lets("c"));
		assertTrue(only.without("a").without("b").lets("c"));
	}
}
