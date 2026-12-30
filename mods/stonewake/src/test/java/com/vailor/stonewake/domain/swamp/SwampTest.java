package com.vailor.stonewake.domain.swamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.stonewake.domain.swamp.Mire.Stage;
import org.junit.jupiter.api.Test;

class SwampTest {
	private static void pass(Mire mire, int ticks, boolean prey, boolean itsTime, boolean near) {
		for (int i = 0; i < ticks; i++) {
			mire.pass(prey, itsTime, near);
		}
	}

	@Test
	void itLiesStillUntilSomebodyComesAndTakesItsTimeToGetUp() {
		Mire mire = new Mire(Stage.LURKS);
		pass(mire, 5000, false, true, true);
		assertEquals(Stage.LURKS, mire.stage());
		mire.pass(true, true, true);
		assertEquals(Stage.RISES, mire.stage());
		pass(mire, Mire.RISES_FOR - 1, true, true, true);
		assertEquals(Stage.RISES, mire.stage());
		mire.pass(true, true, true);
		assertEquals(Stage.STANDS, mire.stage());
	}

	@Test
	void withNobodyLeftItGoesBackToItsWaiting() {
		Mire mire = new Mire(Stage.STANDS);
		pass(mire, 1000, true, true, true);
		pass(mire, Mire.WAITS_FOR - 1, false, true, true);
		assertEquals(Stage.STANDS, mire.stage());
		mire.pass(false, true, true);
		assertEquals(Stage.SINKS, mire.stage());
		pass(mire, Mire.SINKS_FOR, false, true, true);
		assertEquals(Stage.LURKS, mire.stage());
		assertFalse(mire.isGone());
	}

	@Test
	void byDayItGoesForGoodButNotBeforeSomebodysEyes() {
		Mire seen = new Mire(Stage.STANDS);
		pass(seen, 1000, true, false, true);
		assertEquals(Stage.STANDS, seen.stage());
		pass(seen, 1, true, false, false);
		assertEquals(Stage.SINKS, seen.stage());
		pass(seen, Mire.SINKS_FOR - 1, false, false, false);
		assertFalse(seen.isGone());
		seen.pass(false, false, false);
		assertTrue(seen.isGone());

		Mire lurking = new Mire(Stage.LURKS);
		pass(lurking, 1000, false, false, true);
		assertFalse(lurking.isGone());
		lurking.pass(false, false, false);
		assertTrue(lurking.isGone());
	}

	@Test
	void aBlowGetsItUp() {
		for (Stage stage : new Stage[] {Stage.LURKS, Stage.SINKS}) {
			Mire mire = new Mire(stage);
			mire.isHit();
			assertEquals(Stage.RISES, mire.stage());
		}
	}

	@Test
	void axeAndFireHurtItMoreUnlessItStandsInWater() {
		assertEquals(10, Mud.damage(10, false, false, false));
		assertEquals(15, Mud.damage(10, true, false, false));
		assertEquals(15, Mud.damage(10, false, true, false));
		assertEquals(10, Mud.damage(10, true, true, true));
	}

	@Test
	void itHitsWhoeverStaysInFrontAndNobodyWhoSteppedAside() {
		// Yaw 0 is south, 90 is west.
		assertTrue(Blow.hits(0, Blow.BEGINS_WITHIN, 0, 0.3));
		assertTrue(Blow.hits(-Blow.BEGINS_WITHIN, 0, 90, 0.3));
		assertFalse(Blow.hits(Blow.BEGINS_WITHIN, 0, 90, 0.3));
		assertFalse(Blow.hits(0, Blow.REACH + 0.4, 0, 0.3));
		assertFalse(Blow.hits(1.5, 2, 0, 0.3));
		assertFalse(Blow.hits(0, -1, 0, 0.3));
	}
}
