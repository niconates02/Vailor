package com.vailor.encore.domain.rascal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.rascal.HideAndSeek.Find;
import com.vailor.encore.domain.rascal.HideAndSeek.Stage;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HideAndSeekTest {
	private static final UUID ANNA = new UUID(0, 1);
	private static final UUID BEN = new UUID(0, 2);

	private final HideAndSeek game = new HideAndSeek();

	private void tick(int times) {
		for (int i = 0; i < times; i++) {
			game.tick(true);
		}
	}

	private void hideAgain() {
		tick(HideAndSeek.TICKS_TO_TELL);
		game.run();
		game.arrived();
	}

	@Test
	void itTellsBeforeItRuns() {
		game.foundBy(ANNA);
		assertEquals(Stage.TELLS, game.stage());
		tick(HideAndSeek.TICKS_TO_TELL - 1);
		assertThrows(IllegalStateException.class, game::run);
		tick(1);
		game.run();
		assertEquals(Stage.RUNS, game.stage());
	}

	@Test
	void standingBesideItCountsOnce() {
		assertEquals(Find.COUNTS, game.foundBy(ANNA));
		assertEquals(Find.NOTHING, game.foundBy(ANNA));
		tick(HideAndSeek.TICKS_TO_TELL);
		game.gaveUp();
		assertEquals(Find.NOTHING, game.foundBy(ANNA), "it never moved");
		assertEquals(1, game.findsOf(ANNA));
	}

	@Test
	void theThirdFindEarnsItsOnlyPresent() {
		game.foundBy(ANNA);
		hideAgain();
		game.foundBy(ANNA);
		hideAgain();
		assertEquals(Find.EARNS_PRESENT, game.foundBy(ANNA));
		game.settle(ANNA, true);
		assertEquals(Stage.DONE, game.stage());
		tick(HideAndSeek.TICKS_BEFORE_TRYING_AGAIN * 2);
		assertEquals(Find.NOTHING, game.foundBy(ANNA));
		assertEquals(Find.NOTHING, game.foundBy(BEN));
	}

	@Test
	void seekersAreCountedApart() {
		game.foundBy(ANNA);
		hideAgain();
		game.foundBy(ANNA);
		hideAgain();
		assertEquals(Find.COUNTS, game.foundBy(BEN));
	}

	@Test
	void whoMustWaitForAPresentMayPlayOn() {
		for (int i = 0; i < 2; i++) {
			game.foundBy(ANNA);
			hideAgain();
		}
		game.foundBy(ANNA);
		game.settle(ANNA, false);
		assertEquals(Stage.TELLS, game.stage());
		hideAgain();
		assertEquals(Find.EARNS_PRESENT, game.foundBy(ANNA));
	}

	@Test
	void hittingItLosesTheGame() {
		game.foundBy(ANNA);
		hideAgain();
		game.hurtBy(ANNA);
		assertEquals(0, game.findsOf(ANNA));
		assertEquals(Stage.TELLS, game.stage());
	}

	@Test
	void itTriesAgainOnlyWhenWatched() {
		game.foundBy(ANNA);
		game.gaveUp();
		for (int i = 0; i < 1_000; i++) {
			game.tick(false);
		}
		assertEquals(Stage.HIDES, game.stage());
		game.tick(true);
		assertEquals(Stage.TELLS, game.stage());
	}

	@Test
	void aRunThatNeverEndsIsGivenUp() {
		game.foundBy(ANNA);
		tick(HideAndSeek.TICKS_TO_TELL);
		game.run();
		tick(HideAndSeek.TICKS_TO_RUN);
		assertEquals(Stage.HIDES, game.stage());
		assertFalse(game.isFreshlyHidden());
	}

	@Test
	void itForgetsInTheEnd() {
		game.foundBy(ANNA);
		hideAgain();
		assertTrue(game.isUnderWay());
		tick(HideAndSeek.TICKS_TO_FORGET);
		assertFalse(game.isUnderWay());
	}

	@Test
	void hintsComeWhileItHides() {
		tick(HideAndSeek.TICKS_BETWEEN_HINTS - 1);
		assertFalse(game.hintIsDue());
		tick(1);
		assertTrue(game.hintIsDue());
	}

	@Test
	void aSavedGameGoesOnAndCannotStartWithAPresentDue() {
		HideAndSeek loaded = HideAndSeek.resume(false, true, Map.of(ANNA, 99));
		assertEquals(2, loaded.findsOf(ANNA));
		assertEquals(Stage.DONE, HideAndSeek.resume(true, true, Map.of()).stage());
	}

	@Test
	void onlyReachableHiddenPlacesAreFair() {
		assertTrue(new HidingPlace(true, 10, false).isFair());
		assertFalse(new HidingPlace(false, 10, false).isFair());
		assertFalse(new HidingPlace(true, 10, true).isFair());
		assertFalse(new HidingPlace(true, 3, false).isFair());
		assertFalse(new HidingPlace(true, 40, false).isFair());
	}

	@Test
	void onePresentADay() {
		assertTrue(PresentAllowance.allows(null, 5));
		assertFalse(PresentAllowance.allows(100L, 100 + PresentAllowance.TICKS_BETWEEN - 1));
		assertTrue(PresentAllowance.allows(100L, 100 + PresentAllowance.TICKS_BETWEEN));
		assertTrue(PresentAllowance.allows(9_000L, 5), "the clock was set back");
	}
}
