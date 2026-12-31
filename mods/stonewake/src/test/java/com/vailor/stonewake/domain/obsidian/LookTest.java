package com.vailor.stonewake.domain.obsidian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LookTest {
	@ParameterizedTest
	@EnumSource
	void chanceGivesEveryLookOfASizeAndNoOther(Bulk bulk) {
		assertEquals(3, Look.of(bulk).size());
		for (int i = 0; i < 3; i++) {
			assertEquals(Look.of(bulk).get(i), Look.any(bulk, (i + 0.5) / 3));
		}
		assertEquals(bulk, Look.any(bulk, 0).bulk());
		assertEquals(bulk, Look.any(bulk, Math.nextDown(1.0)).bulk());
	}

	@ParameterizedTest
	@EnumSource
	void aNameLeadsBackToItsLook(Look look) {
		assertEquals(look, Look.named(look.id(), look.bulk()));
	}

	@Test
	void whatHasNoNameOrAWrongOneStillHasALookOfItsSize() {
		assertEquals(Look.BULL, Look.named("", Bulk.MIDDLE));
		assertEquals(Look.LONGHORN, Look.named("kid", Bulk.GREAT));
	}

	@Test
	void theBiggerTheStrongerAndTheSlower() {
		for (int i = 1; i < Bulk.values().length; i++) {
			Bulk small = Bulk.values()[i - 1], big = Bulk.values()[i];
			assertTrue(big.health() > small.health() && big.blow() > small.blow() && big.steadiness() > small.steadiness() && big.blowEvery() > small.blowEvery() && big.speed() < small.speed());
		}
	}
}
