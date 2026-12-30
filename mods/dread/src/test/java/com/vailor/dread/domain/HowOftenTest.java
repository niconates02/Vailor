package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HowOftenTest {
	/** The chance that it happens at least once, when it may happen so many times. */
	private static double inAll(double each, int times) {
		return 1 - Math.pow(1 - each, times);
	}

	@Test
	void aNightOfChancesAddsUpToWhatIsMeant() {
		assertEquals(1 / 4.0, inAll(HowOften.LATCHWIGHT, 25), 1.0E-9);
		assertEquals(1 / 4.0, inAll(HowOften.WIGHT, 25), 1.0E-9);
		assertEquals(1 / 12.0, inAll(HowOften.CORTEGE, 25), 1.0E-9);
	}

	@Test
	void theWorstNightIsStillNoCertainty() {
		assertEquals(0.29, inAll(HowOften.CORTEGE * Omens.weight(true, 0), 25), 0.01);
	}

	@Test
	void anHourInTheCavesBringsAboutOne() {
		assertEquals(1, HowOften.SNUFFWICK * 180, 1.0E-9);
	}
}
