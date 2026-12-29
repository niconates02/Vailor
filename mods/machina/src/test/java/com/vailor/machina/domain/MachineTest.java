package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.item.OutputRoom;
import com.vailor.machina.domain.item.SlotRole;
import com.vailor.machina.domain.machine.FuelFire;
import com.vailor.machina.domain.machine.Job;
import com.vailor.machina.domain.machine.MachineProgress;
import com.vailor.machina.domain.machine.MachineStatus;
import com.vailor.machina.domain.machine.RunningLight;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MachineTest {
	private static final Optional<Job> IRON = Optional.of(new Job("iron", 1));
	private static final Optional<Job> GOLD = Optional.of(new Job("gold", 1));
	private final MachineProgress progress = new MachineProgress();

	@Test
	void aJobTakesItsTurnsAtAnySpeedEitherWayRound() {
		for (double speed : new double[] {400, -400, 1.5}) {
			int ticks = 1;
			while (progress.advance(IRON, true, speed) == MachineStatus.WORKING) {
				ticks++;
			}
			assertEquals(1200 / Math.abs(speed), ticks);
			assertEquals(0, progress.workDone());
		}
	}

	@Test
	void aStillShaftPauses() {
		progress.advance(IRON, true, 100);
		MachineStatus status = progress.advance(IRON, true, 0);
		assertEquals(MachineStatus.NOT_TURNING, status);
		assertTrue(status.ready());
		assertEquals(100, progress.workDone());
	}

	@Test
	void fullOutputPausesAndTakesTheLoadOff() {
		progress.advance(IRON, true, 100);
		MachineStatus status = progress.advance(IRON, false, 100);
		assertEquals(MachineStatus.OUTPUT_FULL, status);
		assertFalse(status.ready());
		assertEquals(100, progress.workDone());
	}

	@Test
	void changingOrRemovingTheInputStartsOver() {
		progress.advance(IRON, true, 100);
		progress.advance(IRON, true, 100);
		assertEquals(MachineStatus.WORKING, progress.advance(GOLD, true, 100));
		assertEquals(100, progress.workDone());
		assertEquals(MachineStatus.NO_INPUT, progress.advance(Optional.empty(), true, 100));
		assertEquals(0, progress.workDone());
	}

	@Test
	void restoredProgressContinuesTheSameJob() {
		progress.restore("iron", 1100);
		assertEquals(MachineStatus.FINISHED, progress.advance(IRON, true, 100));
		progress.restore("iron", Double.NaN);
		assertEquals(0, progress.workDone());
	}

	@Test
	void oneFuelBurnsExactlyItsTime() {
		FuelFire fire = new FuelFire();
		int[] fuel = {1};
		int burning = 0;
		while (fire.burn(true, fuel[0] > 0, () -> fuel[0]-- > 0 ? 5 : 0) == FuelFire.Status.BURNING) {
			burning++;
		}
		assertEquals(5, burning);
		assertEquals(0, fuel[0]);
	}

	@Test
	void aFireIsBankedWhileTheEngineCannotTurn() {
		FuelFire fire = new FuelFire();
		assertEquals(FuelFire.Status.BANKED, fire.burn(false, true, () -> { throw new AssertionError("took fuel"); }));
		fire.restore(3, 5);
		assertEquals(FuelFire.Status.BANKED, fire.burn(false, false, () -> 0));
		assertEquals(3, fire.ticksLeft());
		assertTrue(fire.hot(false));
	}

	@Test
	void theLightLingersButGoesOut() {
		RunningLight light = new RunningLight();
		assertFalse(light.update(false));
		assertTrue(light.update(true));
		for (int i = 1; i < RunningLight.LINGER_TICKS; i++) {
			assertTrue(light.update(false));
		}
		assertFalse(light.update(false));
	}

	@Test
	void outputRoomNeedsTheWholeBatch() {
		assertTrue(OutputRoom.fits(0, false, 2, 64));
		assertTrue(OutputRoom.fits(62, true, 2, 64));
		assertFalse(OutputRoom.fits(63, true, 2, 64));
		assertFalse(OutputRoom.fits(1, false, 2, 64));
	}

	@Test
	void automationCannotStealInputsOrLiveFuel() {
		for (SlotRole.Side side : SlotRole.Side.values()) {
			assertFalse(SlotRole.INPUT.releasesTo(side, true));
			assertFalse(SlotRole.FUEL.releasesTo(side, false));
			assertFalse(SlotRole.OUTPUT.acceptsFrom(side));
		}
		assertTrue(SlotRole.FUEL.releasesTo(SlotRole.Side.BOTTOM, true));
		assertTrue(SlotRole.OUTPUT.releasesTo(SlotRole.Side.BOTTOM, false));
	}
}
