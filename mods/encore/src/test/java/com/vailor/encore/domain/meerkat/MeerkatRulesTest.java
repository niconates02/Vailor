package com.vailor.encore.domain.meerkat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MeerkatRulesTest {
	private final WatchDuty duty = new WatchDuty();

	private void tick(int times) {
		for (int i = 0; i < times; i++) {
			duty.tick();
		}
	}

	@Test
	void oneWatchesAtATime() {
		assertTrue(duty.mayTakeOver(false));
		assertFalse(duty.mayTakeOver(true));
	}

	@Test
	void aTurnEndsAndIsFollowedByARest() {
		duty.takeOver();
		tick(WatchDuty.TURN);
		assertFalse(duty.isOnWatch());
		assertFalse(duty.mayTakeOver(false));
		tick(WatchDuty.REST);
		assertTrue(duty.mayTakeOver(false));
	}

	@Test
	void itCallsAtOnceThenKeepsAnInterval() {
		duty.takeOver();
		assertTrue(duty.spot());
		int calls = 0;
		for (int i = 0; i < WatchDuty.TICKS_BETWEEN_CALLS; i++) {
			duty.tick();
			calls += duty.spot() ? 1 : 0;
		}
		assertEquals(1, calls);
	}

	@Test
	void aNewDangerIsCalledAtOnce() {
		duty.takeOver();
		duty.spot();
		tick(WatchDuty.STAYS_ALERT);
		assertTrue(duty.spot());
	}

	@Test
	void itStaysAtItsPostWhileThereIsDanger() {
		duty.takeOver();
		for (int i = 0; i < WatchDuty.TURN * 2; i++) {
			duty.tick();
			duty.spot();
		}
		assertTrue(duty.isOnWatch());
		tick(WatchDuty.STAYS_ALERT);
		assertFalse(duty.isOnWatch());
	}

	@Test
	void onlyTheOneOnWatchCalls() {
		assertFalse(duty.spot());
		assertFalse(duty.isAlarmed());
	}

	@Test
	void anythingAgainstABurrowForbidsIt() {
		assertTrue(new DigLeave(true, true, true, false).isGiven());
		assertFalse(new DigLeave(false, true, true, false).isGiven());
		assertFalse(new DigLeave(true, false, true, false).isGiven());
		assertFalse(new DigLeave(true, true, false, false).isGiven());
		assertFalse(new DigLeave(true, true, true, true).isGiven());
	}
}
