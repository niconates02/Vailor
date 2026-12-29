package com.vailor.harvest.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SoilTest {
	private static final long REST = Soil.REST_TICKS_PER_POINT;

	private static Soil resting(int points) {
		return new Soil(new Fertility(points), 0, false);
	}

	@Test
	void repeatedHarvestsWearSoilOutAndShrinkTheYield() {
		Soil soil = Soil.natural(0);
		int[] produce = new int[4];
		for (int i = 0; i < 4; i++) {
			produce[i] = soil.fertility(0).quality().cropYield().produce();
			soil = soil.planted(0).harvested(0);
		}
		assertArrayEquals(new int[] {3, 3, 2, 1}, produce);
		assertEquals(0, soil.fertility(0).points(), "never below zero");
	}

	@Test
	void restRestoresSoilOnlyToNatural() {
		assertEquals(0, resting(0).fertility(REST - 1).points());
		assertEquals(1, resting(0).fertility(REST).points());
		assertEquals(60, resting(0).fertility(60 * REST).points());
		assertEquals(60, resting(0).fertility(Long.MAX_VALUE).points());
		assertEquals(90, resting(90).fertility(1000 * REST).points(), "richer soil neither gains nor fades");
	}

	@Test
	void plantedSoilDoesNotRest() {
		Soil planted = resting(20).planted(5 * REST);
		assertEquals(25, planted.fertility(5 * REST).points());
		assertEquals(25, planted.fertility(100 * REST).points());
		Soil cleared = planted.cleared(100 * REST);
		assertEquals(25, cleared.fertility(100 * REST).points());
		assertEquals(26, cleared.fertility(101 * REST).points());
	}

	@Test
	void harvestThenClearEqualsClearThenHarvest() {
		Soil planted = resting(50).planted(10);
		assertEquals(planted.harvested(99).cleared(99), planted.cleared(99).harvested(99));
	}

	@Test
	void clearingRestingSoilDoesNotRestartItsRest() {
		assertEquals(resting(10), resting(10).cleared(REST / 2));
	}

	@Test
	void compostEnrichesBeyondNaturalUpToTheCap() {
		assertEquals(90, Soil.natural(0).composted(0).fertility(0).points());
		assertEquals(100, Soil.natural(0).composted(0).composted(0).fertility(0).points());
		assertEquals(SoilQuality.RICH, Soil.natural(0).composted(0).fertility(0).quality());
	}

	@Test
	void compostKeepsRestProgressAndThePlantedState() {
		Soil soil = resting(0).composted(REST + REST / 2);
		assertEquals(31, soil.fertility(REST + REST / 2).points());
		assertEquals(32, soil.fertility(2 * REST).points());
		assertTrue(resting(0).planted(0).composted(5).planted());
	}

	@Test
	void aClockSetBackNeverTakesFertilityAway() {
		assertEquals(30, new Soil(new Fertility(30), 5000, false).fertility(10).points());
	}

	@Test
	void qualityBandEdges() {
		assertEquals(SoilQuality.BARREN, new Fertility(14).quality());
		assertEquals(SoilQuality.POOR, new Fertility(15).quality());
		assertEquals(SoilQuality.POOR, new Fertility(39).quality());
		assertEquals(SoilQuality.FAIR, new Fertility(40).quality());
		assertEquals(SoilQuality.FAIR, new Fertility(74).quality());
		assertEquals(SoilQuality.RICH, new Fertility(75).quality());
		assertThrows(IllegalArgumentException.class, () -> new Fertility(101));
		assertThrows(IllegalArgumentException.class, () -> new Fertility(-1));
	}

	@Test
	void ledgerRemembersOnlyWornOrEnrichedSoil() {
		SoilLedger ledger = SoilLedger.EMPTY;
		for (int i = 0; i < 1000; i++) {
			ledger = ledger.with(i, ledger.at(i, 0).planted(0), 0);
		}
		assertTrue(ledger.isEmpty(), "planting fresh soil stores nothing");

		ledger = ledger.with(1, ledger.at(1, 0).harvested(0), 0);
		ledger = ledger.with(2, ledger.at(2, 0).composted(0), 0);
		assertEquals(Map.of(1, new Soil(new Fertility(40), 0, false), 2, new Soil(new Fertility(90), 0, false)),
				ledger.patches());

		long rested = 20 * REST;
		ledger = ledger.with(3, ledger.at(3, rested).harvested(rested), rested);
		assertEquals(Set.of(2, 3), ledger.patches().keySet(), "recovered soil is forgotten");
	}
}
