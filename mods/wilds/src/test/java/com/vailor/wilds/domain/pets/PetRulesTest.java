package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.pets.Fetching.Lying;
import com.vailor.wilds.domain.pets.Lookout.Sighting;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PetRulesTest {
	private static final double NOBODY = Double.MAX_VALUE;

	@Test
	void fetchesWhatLiesOutOfReach() {
		assertTrue(Fetching.isWorthIt(new Lying(Fetching.LIES_FOR, 10, NOBODY, true)));
	}

	@Test
	void leavesWhatWasJustDropped() {
		assertFalse(Fetching.isWorthIt(new Lying(Fetching.LIES_FOR - 1, 10, NOBODY, true)));
	}

	@Test
	void leavesWhatTheOwnerStandsBesideSoItNeverRunsInCircles() {
		assertFalse(Fetching.isWorthIt(new Lying(100, Fetching.IN_REACH, NOBODY, true)));
	}

	@Test
	void leavesWhatIsTooFarOrDoesNotFit() {
		assertFalse(Fetching.isWorthIt(new Lying(100, Fetching.TOO_FAR + 1, NOBODY, true)));
		assertFalse(Fetching.isWorthIt(new Lying(100, 10, NOBODY, false)));
	}

	@Test
	void leavesWhatLiesBesideAnotherPlayer() {
		assertFalse(Fetching.isWorthIt(new Lying(100, 10, 3, true)));
	}

	@Test
	void callsANewDangerAtOnceAndOnlyOnce() {
		Lookout lookout = new Lookout();
		List<Sighting> zombie = List.of(new Sighting("zombie", 9));
		assertEquals(Optional.empty(), lookout.notice(0, List.of()));
		assertEquals(Optional.of("zombie"), lookout.notice(100, zombie));
		for (int now = 120; now < 100 + Lookout.REPEAT_AFTER; now += 20) {
			assertEquals(Optional.empty(), lookout.notice(now, zombie));
		}
		assertEquals(Optional.of("zombie"), lookout.notice(100 + Lookout.REPEAT_AFTER, zombie));
	}

	@Test
	void callsTheNearestFirstAndTakesABreathBetween() {
		Lookout lookout = new Lookout();
		List<Sighting> both = List.of(new Sighting("zombie", 9), new Sighting("creeper", 4));
		assertEquals(Optional.of("creeper"), lookout.notice(0, both));
		assertEquals(Optional.empty(), lookout.notice(Lookout.BREATH - 1, both));
		assertEquals(Optional.of("zombie"), lookout.notice(Lookout.BREATH, both));
	}

	@Test
	void aSecondKindIsNotHeldBackByTheFirst() {
		Lookout lookout = new Lookout();
		lookout.notice(0, List.of(new Sighting("zombie", 9)));
		assertEquals(Optional.of("spider"),
				lookout.notice(60, List.of(new Sighting("zombie", 2), new Sighting("spider", 12))));
	}
}
