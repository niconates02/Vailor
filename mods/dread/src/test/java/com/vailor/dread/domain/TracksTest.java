package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TracksTest {
	private final Tracks tracks = new Tracks(3, 2, 10);

	private List<Integer> walk(int blocks) {
		List<Integer> marks = new ArrayList<>();
		for (int x = 0; x < blocks; x++) {
			Spot here = new Spot(x, 64, 0);
			if (tracks.isDueAt(here)) {
				tracks.left(here);
				marks.add(x);
			}
		}
		return marks;
	}

	@Test
	void aFewInARowAndThenNoneForAWhile() {
		assertEquals(List.of(0, 2, 4, 14, 16, 18, 28), walk(30));
	}

	@Test
	void aMarkThatFoundNoGroundStaysDue() {
		assertTrue(tracks.isDueAt(new Spot(0, 64, 0)));
		assertTrue(tracks.isDueAt(new Spot(1, 64, 0)));
	}

	@Test
	void standingStillLeavesOne() {
		tracks.left(new Spot(0, 64, 0));
		assertFalse(tracks.isDueAt(new Spot(0, 90, 0)));
	}

	@Test
	void rowsMustBeFurtherApartThanTheirMarks() {
		assertThrows(IllegalArgumentException.class, () -> new Tracks(3, 5, 2));
	}
}
