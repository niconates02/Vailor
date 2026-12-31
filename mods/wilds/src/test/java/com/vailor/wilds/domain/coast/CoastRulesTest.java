package com.vailor.wilds.domain.coast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CoastRulesTest {
	@Test
	void aGroupComesTogetherOrNotAtAll() {
		int came = 0;
		for (int moment = 0; moment < 6000; moment++) {
			boolean first = Arrival.comes(42, moment, 3, -8, 3);
			assertEquals(first, Arrival.comes(42, moment, 3, -8, 3));
			came += first ? 1 : 0;
		}
		assertEquals(2000, came, 200);
		int places = 0;
		for (int x = -40; x < 40; x++) {
			for (int z = -40; z < 40; z++) {
				places += Arrival.comes(42, 0, x, z, 4) ? 1 : 0;
			}
		}
		assertEquals(1600, places, 200);
	}

	@Test
	void familiesOfOttersSettleFarApart() {
		assertTrue(HomeWater.APART > 64);
		int last = Integer.MIN_VALUE;
		for (int x = -800; x < 800; x++) {
			if (HomeWater.isMiddle(x, 90)) {
				assertTrue(last == Integer.MIN_VALUE || x == last + 1 || x - last >= HomeWater.APART);
				last = x;
			}
		}
		assertTrue(last > 0);
	}

	@Test
	void anOtterLeavesAtMostOneShellADay() {
		assertTrue(ShellGift.READY.isLeft(5, 0.1F));
		assertFalse(ShellGift.READY.isLeft(5, 0.9F));
		ShellGift later = ShellGift.after(100);
		assertFalse(later.isLeft(24099, 0));
		assertTrue(later.isLeft(24100, 0));
	}

	@Test
	void aGullMindsSpeedAndNotCompany() {
		assertFalse(Fright.takes(0.5, 0));
		assertFalse(Fright.takes(2.5, 0.065));
		assertTrue(Fright.takes(5, 0.216));
		assertTrue(Fright.takes(7.5, 0.281));
		assertFalse(Fright.takes(10.5, 5));
	}

	@Test
	void aBoatIsFollowedForAWhileAndThenLeftAlone() {
		BoatTrip trip = BoatTrip.NONE;
		assertTrue(trip.mayFollow(0));
		trip = trip.follow(1000).follow(1500);
		assertTrue(trip.mayFollow(1899));
		assertFalse(trip.mayFollow(1900));
		trip = trip.leave(1900);
		assertFalse(trip.mayFollow(7899));
		assertTrue(trip.mayFollow(7900));
		assertEquals(trip, trip.leave(3000));
	}

	@Test
	void everyTunaHasItsOwnPlace() {
		Set<Shoal.Place> places = new HashSet<>();
		for (int number = 1; number < 7; number++) {
			assertTrue(places.add(Shoal.of(number)));
			assertTrue(Shoal.of(number).back() > 0);
		}
		assertNotEquals(Shoal.of(1).left(), Shoal.of(2).left());
		assertThrows(IllegalArgumentException.class, () -> Shoal.of(0));
		assertEquals(1, Shoal.haste(0));
		assertTrue(Shoal.haste(3) > 1.3 && Shoal.haste(100) <= 1.7);
	}

	@Test
	void aSprintEndsAndCannotBeRepeatedAtOnce() {
		Sprint sprint = Sprint.NONE.again(0);
		assertTrue(sprint.isOn(49));
		assertFalse(sprint.isOn(50));
		assertFalse(sprint.again(100).isOn(100));
		assertTrue(sprint.again(160).isOn(160));
	}
}
