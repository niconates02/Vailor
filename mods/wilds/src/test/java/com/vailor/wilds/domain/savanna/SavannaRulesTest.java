package com.vailor.wilds.domain.savanna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.savanna.Hearing.Reaction;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SavannaRulesTest {
	private static final double WALKING = 0.216;
	private static final double SNEAKING = 0.065;
	private final UUID someone = UUID.randomUUID();

	@Test
	void anElephantHoldsAGrudgeForThreeDaysAndANewHurtStartsItAgain() {
		Grudges grudges = new Grudges(Map.of());
		assertFalse(grudges.holdsAgainst(someone, 0));
		grudges.remember(someone, 100);
		assertTrue(grudges.holdsAgainst(someone, 100 + Grudges.LASTS - 1));
		assertFalse(grudges.holdsAgainst(someone, 100 + Grudges.LASTS));
		grudges.remember(someone, 5000);
		assertTrue(grudges.holdsAgainst(someone, 100 + Grudges.LASTS));
	}

	@Test
	void grudgesSurviveSavingButOldOnesAreDropped() {
		Grudges grudges = new Grudges(Map.of(someone, 500L, UUID.randomUUID(), 50L));
		Map<UUID, Long> saved = grudges.stillHeld(100);
		assertEquals(Map.of(someone, 500L), saved);
		assertTrue(new Grudges(saved).holdsAgainst(someone, 499));
	}

	@Test
	void aRhinoNeverNoticesWhoStandsStillOrSneaks() {
		Hearing hearing = new Hearing();
		for (int i = 0; i < 200; i++) {
			assertEquals(Reaction.IGNORES, hearing.hear(i % 2 == 0 ? 0 : SNEAKING, 1));
		}
	}

	@Test
	void aRhinoListensBeforeItCharges() {
		Hearing hearing = new Hearing();
		assertEquals(Reaction.LISTENS, hearing.hear(WALKING, 1));
		int more = 0;
		while (hearing.hear(WALKING, 1) != Reaction.CHARGES) {
			more++;
		}
		assertTrue(more >= 1 && more < 6, "took " + more);
	}

	@Test
	void aRhinoForgetsWhoStopsAndDoesNotHearWhatIsFarAway() {
		Hearing hearing = new Hearing();
		hearing.hear(WALKING, 2);
		hearing.hear(WALKING, 2);
		assertEquals(Reaction.LISTENS, hearing.reaction());
		for (int i = 0; i < 6; i++) {
			hearing.hear(0, 2);
		}
		assertEquals(Reaction.IGNORES, hearing.reaction());
		for (int i = 0; i < 50; i++) {
			assertEquals(Reaction.IGNORES, hearing.hear(1, Hearing.RANGE));
		}
	}
}
