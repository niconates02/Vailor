package com.vailor.wilds.domain.river;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.river.Territory.Phase;
import org.junit.jupiter.api.Test;

class RiverRulesTest {
	private static Territory gapedAt(double distance, boolean struck, int ticks) {
		Territory territory = new Territory(Territory.TOO_CLOSE, struck);
		for (int i = 0; i < ticks; i++) {
			territory.tick(distance);
		}
		return territory;
	}

	@Test
	void aHippoGivesThreeSecondsOfWarningEvenAtArmsLength() {
		assertEquals(Phase.GAPING, gapedAt(0, false, Territory.GAPES_FOR - 1).phase());
		assertEquals(Phase.CHARGING, gapedAt(0, false, Territory.GAPES_FOR).phase());
		assertTrue(Territory.GAPES_FOR >= 60);
	}

	@Test
	void whoeverHasLeftByTheEndOfTheGapeIsNotCharged() {
		Territory territory = gapedAt(3, false, Territory.GAPES_FOR - 1);
		assertEquals(Phase.OVER, territory.tick(Territory.TOO_CLOSE + 0.01));
		assertEquals(Phase.OVER, territory.tick(1), "a new visit needs a new warning");
		assertEquals(Phase.CHARGING, gapedAt(3, false, Territory.GAPES_FOR - 1).tick(Territory.TOO_CLOSE));
	}

	@Test
	void hurtingItEarnsAShorterWarningAndNoWayOut() {
		assertEquals(Phase.GAPING, gapedAt(12, true, Territory.GAPES_WHEN_STRUCK - 1).phase());
		assertEquals(Phase.CHARGING, gapedAt(12, true, Territory.GAPES_WHEN_STRUCK).phase());
	}

	@Test
	void aChargeEndsWithOneBlowOrWithDistanceOrWithTime() {
		Territory bitten = gapedAt(3, false, Territory.GAPES_FOR);
		bitten.madeItsPoint();
		assertEquals(Phase.OVER, bitten.tick(1));
		assertEquals(Phase.OVER, gapedAt(3, false, Territory.GAPES_FOR).tick(Territory.TOO_CLOSE + Territory.CHASES + 0.1));
		assertEquals(Phase.CHARGING, gapedAt(3, false, Territory.GAPES_FOR + Territory.CHARGES_FOR - 1).phase());
		assertEquals(Phase.OVER, gapedAt(3, false, Territory.GAPES_FOR + Territory.CHARGES_FOR).phase());
	}

	@Test
	void aStretchOfRiverHasOneTotalForEveryKind() {
		assertTrue(RiverLife.hasRoomFor(0, 0, 1));
		assertTrue(RiverLife.hasRoomFor(RiverLife.MOST - 1, 0, 4));
		assertFalse(RiverLife.hasRoomFor(RiverLife.MOST, 0, 4), "full of others");
		assertFalse(RiverLife.hasRoomFor(4, 4, 4), "full of its own");
		assertFalse(RiverLife.hasRoomFor(0, 0, 0));
	}

	@Test
	void aCapybaraCalmsEverythingNearbyButNotWhoeverWasJustStruck() {
		assertTrue(Peace.calms(Peace.REACHES, Long.MAX_VALUE));
		assertFalse(Peace.calms(Peace.REACHES + 0.01, Long.MAX_VALUE));
		assertFalse(Peace.calms(1, 0));
		assertFalse(Peace.calms(1, Peace.SMARTS_FOR));
		assertTrue(Peace.calms(1, Peace.SMARTS_FOR + 1));
	}

	@Test
	void aSnappingTurtleHissesFirstAndForgivesAStepBack() {
		Snap snap = new Snap();
		for (int i = 1; i < Snap.HISSES_FOR; i++) {
			assertEquals(Snap.Phase.HISSING, snap.tick(0));
		}
		assertEquals(Snap.Phase.SNAPPING, snap.tick(Snap.TOO_CLOSE));
		assertEquals(Snap.Phase.OVER, snap.tick(Snap.TOO_CLOSE + 0.01));
		assertEquals(Snap.Phase.OVER, snap.tick(0));
	}

	@Test
	void anOldCatfishTakesOnlyWhatIsReallyLostAndOnlyWhatFits() {
		assertFalse(Swallowing.takes(Swallowing.LOST_AFTER - 1, 0));
		assertTrue(Swallowing.takes(Swallowing.LOST_AFTER, Swallowing.ROOM - 1));
		assertFalse(Swallowing.takes(Swallowing.LOST_AFTER, Swallowing.ROOM));
		assertTrue(Swallowing.LOST_AFTER < 6000, "before the game removes it");
	}

	@Test
	void aShoalStripsMeatBiteByBiteAndLeavesABoneInEveryOtherPiece() {
		assertFalse(Shoal.finishesPiece(0));
		assertFalse(Shoal.finishesPiece(Shoal.BITES_A_PIECE - 1));
		assertTrue(Shoal.leavesBone(Shoal.BITES_A_PIECE));
		assertTrue(Shoal.finishesPiece(2 * Shoal.BITES_A_PIECE) && !Shoal.leavesBone(2 * Shoal.BITES_A_PIECE));
	}
}
