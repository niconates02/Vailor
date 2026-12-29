package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.lift.Haul;
import com.vailor.machina.domain.lift.Ties;
import com.vailor.machina.domain.lift.Ties.Result;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TiesTest {
	private final Ties<String> ties = new Ties<>();

	private static Map<Spot, String> row(int from, int to, String kind) {
		Map<Spot, String> row = new HashMap<>();
		for (int x = from; x <= to; x++) {
			row.put(new Spot(x, 0, 0), kind);
		}
		return row;
	}

	@Test
	void bundlesThatShareABlockBecomeOne() {
		assertEquals(Result.TIED, ties.tie(row(0, 3, "log")));
		assertEquals(Result.TIED, ties.tie(row(6, 8, "bars")));
		assertEquals(2, ties.all().size());
		assertEquals(Result.TIED, ties.tie(row(3, 6, "plank")));
		assertEquals(1, ties.all().size());
		assertEquals(9, ties.at(new Spot(8, 0, 0)).size());
		assertEquals("plank", ties.at(new Spot(0, 0, 0)).get(new Spot(3, 0, 0)));
	}

	@Test
	void neighboursStayApartUnlessTied() {
		ties.tie(row(0, 3, "log"));
		ties.tie(row(4, 6, "log"));
		assertEquals(4, ties.at(new Spot(0, 0, 0)).size());
		assertTrue(ties.at(new Spot(7, 0, 0)).isEmpty());
	}

	@Test
	void whatCannotBeLiftedAsOneIsRefusedWhole() {
		ties.tie(row(0, 3, "log"));
		assertEquals(Result.APART, ties.tie(Map.of(new Spot(0, 0, 0), "log", new Spot(9, 0, 0), "log")));
		assertEquals(Result.APART, ties.tie(Map.of()));
		assertEquals(Result.TOO_MUCH, ties.tie(row(3, 64, "log")));
		assertEquals(4, ties.at(new Spot(0, 0, 0)).size());
		assertEquals(Result.TIED, ties.tie(row(3, 63, "log")));
	}

	@Test
	void aBrokenBlockLeavesTheRestTied() {
		ties.tie(row(0, 6, "log"));
		ties.drop(new Spot(2, 0, 0));
		assertEquals(2, ties.at(new Spot(0, 0, 0)).size());
		assertEquals(4, ties.at(new Spot(6, 0, 0)).size());
		assertTrue(ties.at(new Spot(2, 0, 0)).isEmpty());
		assertTrue(ties.untie(new Spot(4, 0, 0)));
		assertFalse(ties.untie(new Spot(4, 0, 0)));
		assertEquals(1, ties.all().size());
	}

	@Test
	void aBundleMovesAsOne() {
		ties.tie(row(0, 3, "log"));
		ties.move(new Spot(1, 0, 0), true);
		assertTrue(ties.at(new Spot(1, 0, 0)).isEmpty());
		assertEquals(4, ties.at(new Spot(1, 1, 0)).size());
		ties.move(new Spot(3, 1, 0), false);
		assertEquals(row(0, 3, "log"), ties.at(new Spot(0, 0, 0)));
	}

	@Test
	void aBundleMovesOverOldTies() {
		ties.tie(Map.of(new Spot(0, 1, 0), "log", new Spot(1, 1, 0), "log", new Spot(2, 1, 0), "log"));
		ties.tie(row(0, 1, "bars"));
		ties.move(new Spot(0, 0, 0), true);
		assertEquals(2, ties.at(new Spot(0, 1, 0)).size());
		assertEquals("bars", ties.at(new Spot(0, 1, 0)).get(new Spot(1, 1, 0)));
		assertEquals(1, ties.at(new Spot(2, 1, 0)).size());
	}

	/** Whatever is done to them, bundles hang together, fit a rope and share nothing. */
	@Test
	void bundlesStaySound() {
		Random random = new Random(9);
		for (int i = 0; i < 3000; i++) {
			Spot spot = new Spot(random.nextInt(7), random.nextInt(7), random.nextInt(7));
			switch (random.nextInt(6)) {
				case 0 -> ties.drop(spot);
				case 1 -> {
					if (random.nextInt(6) == 0) {
						ties.untie(spot);
					}
				}
				case 2 -> ties.move(spot, random.nextBoolean());
				default -> {
					Map<Spot, String> blocks = new HashMap<>();
					for (int x = 0; x <= random.nextInt(3); x++) {
						for (int y = 0; y <= random.nextInt(3); y++) {
							blocks.put(new Spot(spot.x() + x, spot.y() + y, spot.z()), "log");
						}
					}
					ties.tie(blocks);
				}
			}
			Set<Spot> seen = new HashSet<>();
			for (Map<Spot, String> bundle : ties.all()) {
				assertEquals(bundle.keySet(), Haul.grab(bundle.keySet().iterator().next(), bundle::containsKey).orElseThrow());
				assertTrue(bundle.keySet().stream().allMatch(seen::add), "a block in two bundles");
			}
		}
	}
}
