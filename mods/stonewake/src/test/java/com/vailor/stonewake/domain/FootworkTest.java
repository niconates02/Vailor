package com.vailor.stonewake.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.stonewake.domain.Footwork.Spot;
import java.util.List;
import org.junit.jupiter.api.Test;

class FootworkTest {
	private static final Spot HERE = new Spot(10, 10);

	@Test
	void itCoversCloseToWhoeverItProtectsAndNeverBeyondTheMiddle() {
		assertEquals(new Spot(11.5, 10), Footwork.between(HERE, new Spot(16, 10)));
		assertEquals(new Spot(10, 9), Footwork.between(HERE, new Spot(10, 8)));
		assertEquals(HERE, Footwork.between(HERE, HERE));
	}

	@Test
	void inTheWayIsOnlyWhoeverStandsCloseAheadOfSomebodyWhoWalks() {
		Spot east = new Spot(0.2, 0);
		assertTrue(Footwork.isInTheWay(HERE, east, new Spot(12, 10)));
		assertTrue(Footwork.isInTheWay(HERE, east, new Spot(11.5, 11)));
		assertFalse(Footwork.isInTheWay(HERE, east, new Spot(14, 10)), "too far");
		assertFalse(Footwork.isInTheWay(HERE, east, new Spot(8, 10)), "behind");
		assertFalse(Footwork.isInTheWay(HERE, east, new Spot(10, 12)), "beside");
		assertFalse(Footwork.isInTheWay(HERE, new Spot(0.02, 0), new Spot(12, 10)), "only turning around");
		assertFalse(Footwork.isInTheWay(HERE, new Spot(0, 0), new Spot(12, 10)), "standing");
	}

	@Test
	void behindIsThreeStepsBack() {
		assertEquals(new Spot(10, 13), Footwork.behind(HERE, new Spot(0, -0.25)));
		assertEquals(HERE, Footwork.behind(HERE, new Spot(0, 0)));
	}

	@Test
	void inViewIsWhoeverStandsWhereSomebodyLooks() {
		Spot south = new Spot(0, 1);
		assertTrue(Footwork.isInView(HERE, south, new Spot(10, 13)));
		assertTrue(Footwork.isInView(HERE, south, new Spot(12, 13)));
		assertFalse(Footwork.isInView(HERE, south, new Spot(13, 12)));
		assertFalse(Footwork.isInView(HERE, south, new Spot(10, 7)), "behind");
	}

	@Test
	void aGoodPlaceIsBesideOrBehindAndTheNearestFirst() {
		Spot south = new Spot(0, 1);
		for (Spot stands : List.of(new Spot(11, 13), new Spot(9, 13), new Spot(10, 13))) {
			List<Spot> places = Footwork.besideOrBehind(HERE, south, stands);
			assertEquals(7, places.size());
			for (Spot place : places) {
				assertFalse(Footwork.isInView(HERE, south, place));
				double away = Math.hypot(place.x() - 10, place.z() - 10);
				assertTrue(away >= 3 && away <= 4, "it stands " + away + " away");
			}
			assertTrue((places.getFirst().x() - 10) * (stands.x() - 10) >= 0, "not around its owner to the other side");
		}
	}

	@Test
	void withNoOtherPlaceItStepsBack() {
		assertEquals(13.6, Footwork.back(HERE, new Spot(12, 10)).x(), 1.0E-9);
		assertEquals(HERE, Footwork.back(HERE, HERE));
	}
}
