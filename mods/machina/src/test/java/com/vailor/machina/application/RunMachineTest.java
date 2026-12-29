package com.vailor.machina.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vailor.machina.domain.item.OutputRoom;
import com.vailor.machina.domain.machine.Job;
import com.vailor.machina.domain.machine.MachineProgress;
import com.vailor.machina.domain.machine.MachineStatus;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RunMachineTest {
	/** Doubles its input and counts items, so any loss or duplicate shows. */
	private static final class CountingBench implements Workbench {
		int input;
		int output;

		@Override
		public Optional<Job> wantedJob() {
			return input > 0 ? Optional.of(new Job("ore", 1)) : Optional.empty();
		}

		@Override
		public boolean outputHasRoom() {
			return OutputRoom.fits(output, true, 2, 64);
		}

		@Override
		public void finishJob() {
			input--;
			output += 2;
		}
	}

	@Test
	void everyInputBecomesTwoOutputsAndAFullOutputHoldsTheRest() {
		CountingBench bench = new CountingBench();
		bench.input = 40;
		MachineProgress progress = new MachineProgress();
		MachineStatus last = null;
		for (int tick = 0; tick < 1000; tick++) {
			last = RunMachine.tick(progress, tick % 3 == 0 ? 0 : 240, bench);
			assertEquals(80, bench.input * 2 + bench.output);
		}
		assertEquals(MachineStatus.OUTPUT_FULL, last);
		assertEquals(64, bench.output);
	}
}
