package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.drive.Axis;
import com.vailor.machina.domain.drive.Creak;
import com.vailor.machina.domain.drive.SailPlan;
import com.vailor.machina.domain.drive.SailPlan.Problem;
import com.vailor.machina.domain.drive.WaterPush;
import com.vailor.machina.domain.drive.Wind;
import org.junit.jupiter.api.Test;

class MillTest {
	@Test
	void sailsMustBalance() {
		assertEquals(Problem.NO_SAILS, SailPlan.of(0, 0, 0, 0).problem());
		assertEquals(Problem.UNEVEN, SailPlan.of(3, 2, 0, 0).problem());
		assertEquals(Problem.UNEVEN, SailPlan.of(3, 3, 3, 0).problem());
		assertEquals(Problem.UNEVEN, SailPlan.of(3, 3, 4, 4).problem());
		assertEquals(Problem.TOO_SHORT, SailPlan.of(1, 1, 1, 1).problem());
		assertEquals(Problem.TOO_LONG, SailPlan.of(9, 9, 0, 0).problem());
		assertTrue(SailPlan.of(0, 0, 2, 2).sound());
		assertTrue(SailPlan.of(8, 8, 8, 8).sound());
	}

	@Test
	void biggerSailsAreStronger() {
		assertEquals(4, SailPlan.of(2, 2, 0, 0).strength());
		assertEquals(8, SailPlan.of(2, 2, 2, 2).strength());
		assertEquals(32, SailPlan.of(8, 8, 8, 8).strength());
	}

	@Test
	void theSweptDiscHoldsTheSailsAndLittleElse() {
		SailPlan upright = SailPlan.of(3, 3, 0, 0);
		assertTrue(upright.holdsSail(0, 3) && upright.holdsSail(0, -1));
		assertFalse(upright.holdsSail(3, 0) || upright.holdsSail(0, 4) || upright.holdsSail(0, 0));
		assertTrue(SailPlan.of(3, 3, 3, 3).holdsSail(-3, 0));
		assertFalse(SailPlan.of(3, 3, 3, 3).holdsSail(1, 1));
		assertTrue(upright.sweeps(2, 2) && upright.sweeps(3, 1));
		assertFalse(upright.sweeps(3, 3) || upright.sweeps(4, 0));
	}

	@Test
	void windGrowsWithHeightAndBadWeather() {
		assertEquals(8, Wind.speed(-30, false, false));
		assertEquals(8, Wind.speed(15, false, false));
		assertEquals(10, Wind.speed(32, false, false));
		assertEquals(16, Wind.speed(1000, false, false));
		assertEquals(14, Wind.speed(32, true, false));
		assertEquals(24, Wind.speed(1000, true, true));
	}

	@Test
	void theHubCanSayWhereItsWindComesFrom() {
		assertEquals(0, Wind.fromHeight(-5));
		assertEquals(2, Wind.fromHeight(40));
		assertEquals(Wind.MOST_FROM_HEIGHT, Wind.fromHeight(300));
		assertEquals(4, Wind.fromWeather(true, false));
		for (int height = -20; height < 200; height += 7) {
			assertEquals(Wind.CALMEST + Wind.fromHeight(height) + Wind.fromWeather(true, true), Wind.speed(height, true, true));
		}
	}

	@Test
	void aFasterMillCreaksMoreOftenAndHigher() {
		assertEquals(2, creaksInAMinute(1));
		assertEquals(16, creaksInAMinute(8));
		assertEquals(48, creaksInAMinute(-24));
		assertEquals(0, creaksInAMinute(0));
		assertTrue(Creak.pitch(24) > Creak.pitch(8));
		assertEquals(Creak.pitch(24), Creak.pitch(-24));
		assertTrue(Creak.pitch(0) >= 0.5 && Creak.pitch(256) <= 1.4F);
	}

	private static int creaksInAMinute(double speed) {
		int creaks = 0;
		double degreesPerTick = speed * 360 / 1200;
		for (int tick = 0; tick < 1200; tick++) {
			creaks += Creak.between(1 + tick * degreesPerTick, 1 + (tick + 1) * degreesPerTick) ? 1 : 0;
		}
		return creaks;
	}

	@Test
	void waterUnderAndBesideAWheelAddsUpAndOpposesAcross() {
		WaterPush under = new WaterPush(Axis.Z);
		under.add(0, -1, 0, 1, 0, 0);
		assertEquals(1, under.direction());
		under.add(1, 0, 0, 0, -1, 0);
		assertEquals(0, under.direction());
		WaterPush falling = new WaterPush(Axis.X);
		falling.add(0, 0, 1, 0, -1, 0);
		assertEquals(1, falling.direction());
		WaterPush back = new WaterPush(Axis.X);
		back.add(0, -1, 0, 0, 0, 1);
		assertEquals(-1, back.direction());
		WaterPush still = new WaterPush(Axis.X);
		still.add(0, -1, 0, 0, 0, 0);
		assertEquals(0, still.direction());
	}
}
