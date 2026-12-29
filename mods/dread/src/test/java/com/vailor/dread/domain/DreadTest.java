package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class DreadTest {
	private static final Dread SOME = new Dread(50);

	private static Exposure to(double nearness, boolean seen, boolean lit) {
		return Exposure.to(List.of(new Presence(nearness, seen)), lit);
	}

	private static Exposure safe(boolean lit) {
		return Exposure.to(List.of(), lit);
	}

	@Test
	void staysBetweenZeroAndAHundred() {
		assertEquals(100, new Dread(99).after(to(1, true, false), 60).value());
		assertEquals(0, new Dread(1).after(safe(true), 60).value());
		assertEquals(0, new Dread(-5).value());
		assertEquals(0, new Dread(Double.NaN).value());
	}

	@Test
	void risesWhenAThreatIsNearEvenUnseen() {
		assertTrue(SOME.after(to(0.5, false, false), 1).value() > 50);
	}

	@Test
	void risesFasterWhenNearerAndWhenSeen() {
		double far = SOME.after(to(0.2, false, false), 1).value();
		double near = SOME.after(to(0.9, false, false), 1).value();
		double farButSeen = SOME.after(to(0.2, true, false), 1).value();
		assertTrue(near > far);
		assertTrue(farButSeen > near);
	}

	@Test
	void lightSoftensAThreatButDoesNotCancelIt() {
		double dark = SOME.after(to(0.5, true, false), 1).value();
		double lit = SOME.after(to(0.5, true, true), 1).value();
		assertTrue(lit > 50 && lit < dark);
	}

	@Test
	void fallsInSafetyAndFasterInLight() {
		double dark = SOME.after(safe(false), 1).value();
		double lit = SOME.after(safe(true), 1).value();
		assertTrue(dark < 50 && lit < dark);
	}

	@Test
	void aCrowdFrightensNoMoreThanItsWorstMember() {
		var crowd = Exposure.to(Collections.nCopies(10, new Presence(0.5, true)), false);
		assertEquals(SOME.after(to(0.5, true, false), 1), SOME.after(crowd, 1));
	}

	@Test
	void aThreatOutOfReachIsNoThreat() {
		assertTrue(Exposure.to(List.of(Presence.at(40, 40, true)), true).isSafe());
		assertEquals(0.75, Presence.at(10, 40, false).nearness());
	}

	@Test
	void timeCannotRunBackwards() {
		assertThrows(IllegalArgumentException.class, () -> SOME.after(safe(true), -1));
	}
}
