package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TrailTest {
	private static Spot at(double x, double z) {
		return new Spot(x, 0, z);
	}

	@Test
	void leadsRoundCornersAndNotAcrossThem() {
		Trail trail = new Trail(20);
		for (double x = 0; x <= 5; x += 0.5) {
			trail.add(at(x, 0));
		}
		for (double z = 0.5; z <= 3; z += 0.5) {
			trail.add(at(5, z));
		}
		Spot back = trail.behind(at(5, 3), 4);
		assertEquals(4, back.x(), 1.0E-6);
		assertEquals(0, back.z(), 1.0E-6);
	}

	@Test
	void forgetsWhatIsTooFarBack() {
		Trail trail = new Trail(5);
		for (double x = 0; x <= 100; x += 0.5) {
			trail.add(at(x, 0));
		}
		assertEquals(95, trail.behind(at(100, 0), 50).x(), 0.51);
	}

	@Test
	void withNoWayYetEverythingIsWhereItBegan() {
		assertEquals(at(1, 1), new Trail(5).behind(at(1, 1), 3));
	}

	@Test
	void onlyAStepThroughTheLineCrossesIt() {
		List<Spot> line = List.of(at(0, 0), at(2, 0), at(4, 0));
		assertTrue(Crossing.crosses(at(3, 1), at(3, -1), line, 2));
		assertFalse(Crossing.crosses(at(3, 2), at(3, 1), line, 2), "only came nearer");
		assertFalse(Crossing.crosses(at(6, 1), at(6, -1), line, 2), "behind the last");
		assertFalse(Crossing.crosses(new Spot(3, 9, 1), new Spot(3, 9, -1), line, 2), "far above");
	}

	@Test
	void rainAndNewMoonMakeItLikelier() {
		assertEquals(1, Omens.weight(false, 1));
		assertEquals(2, Omens.weight(true, 1));
		assertEquals(2, Omens.weight(false, 0));
		assertEquals(4, Omens.weight(true, 0));
	}
}
