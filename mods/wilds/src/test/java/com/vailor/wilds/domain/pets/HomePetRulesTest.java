package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.pets.Walls.Foothold;
import com.vailor.wilds.domain.pets.Walls.Side;
import java.util.List;
import org.junit.jupiter.api.Test;

class HomePetRulesTest {
	private static final Spot EARS = new Spot(0, 64, 0);

	@Test
	void aFennecHearsOnlyWhatMovesUnderground() {
		assertTrue(Hearing.hears(EARS, new Spot(5, 55, 0), 0.1, true));
		assertFalse(Hearing.hears(EARS, new Spot(5, 55, 0), 0, true));
		assertFalse(Hearing.hears(EARS, new Spot(5, 55, 0), 0.1, false));
		assertFalse(Hearing.hears(EARS, new Spot(5, 63, 0), 0.1, true));
		assertFalse(Hearing.hears(EARS, new Spot(5, 40, 0), 0.1, true));
		assertFalse(Hearing.hears(EARS, new Spot(14, 55, 0), 0.1, true));
	}

	@Test
	void aChameleonReachesItsColourAndStopsThere() {
		int colour = Tint.AT_EASE;
		int wanted = Tint.within(0x0000FF);
		assertEquals(0x3838FF, wanted);
		int first = Tint.towards(colour, wanted);
		assertTrue(first != colour && first != wanted);
		for (int i = 0; i < 40; i++) {
			colour = Tint.towards(colour, wanted);
		}
		assertEquals(wanted, colour);
	}

	@Test
	void aTortoiseSleepsOnlyInTheColdAndAFireOrAMealKeepsItUp() {
		assertTrue(Dugout.isTooCold(true, 0));
		assertFalse(Dugout.isTooCold(true, 13));
		assertFalse(Dugout.isTooCold(false, 0));
		assertTrue(Dugout.sleeps(true, true, 0, 50));
		assertFalse(Dugout.sleeps(true, false, 0, 50));
		assertFalse(Dugout.sleeps(true, true, 40, 50));
		assertTrue(Dugout.sleeps(true, true, 40, 50 + Dugout.AWAKE_AFTER_MEAL));
	}

	/** A room of 5 by 4 by 5 with a pillar in the middle that does not reach the ceiling. */
	private static final Walls.Blocks ROOM = new Walls.Blocks() {
		private boolean solid(int x, int y, int z) {
			return x < 0 || x > 4 || y < 0 || y > 3 || z < 0 || z > 4 || x == 2 && z == 2 && y < 2;
		}

		@Override
		public boolean isOpen(int x, int y, int z) {
			return !solid(x, y, z);
		}

		@Override
		public boolean isFirm(int x, int y, int z, Side towards) {
			return solid(x, y, z);
		}
	};

	@Test
	void aGeckoFindsItsWayFromTheFloorToTheCeiling() {
		Foothold start = new Foothold(1, 0, 1, Side.DOWN);
		List<Foothold> way = Walls.way(start, at -> at.side() == Side.UP, ROOM, 500);
		assertEquals(Side.UP, way.getLast().side());
		assertTrue(way.size() <= 7, "a detour: " + way);
		Foothold before = start;
		for (Foothold step : way) {
			assertTrue(Walls.next(before, ROOM).contains(step), "jumped to " + step);
			before = step;
		}
	}

	@Test
	void aGeckoGetsOverTheEdgeOfAPillar() {
		Foothold side = new Foothold(1, 1, 2, Side.EAST);
		assertEquals(new Foothold(2, 2, 2, Side.DOWN), Walls.way(side, at -> at.y() == 2 && at.side() == Side.DOWN, ROOM, 500).getLast());
	}

	@Test
	void aGeckoWithNowhereToGoStays() {
		assertTrue(Walls.way(new Foothold(1, 0, 1, Side.DOWN), at -> at.x() > 9, ROOM, 5000).isEmpty());
	}
}
