package com.vailor.machina.application;

import com.vailor.machina.domain.machine.Job;
import com.vailor.machina.domain.machine.MachineProgress;
import com.vailor.machina.domain.machine.MachineStatus;
import java.util.Optional;

/** One tick of a processing machine. The input stays in its slot until the result replaces it. */
public final class RunMachine {
	private RunMachine() {
	}

	/** @param speed turns a minute of the machine's shaft */
	public static MachineStatus tick(MachineProgress progress, double speed, Workbench bench) {
		Optional<Job> job = bench.wantedJob();
		MachineStatus status = progress.advance(job, job.isPresent() && bench.outputHasRoom(), speed);
		if (status == MachineStatus.FINISHED) {
			bench.finishJob();
		}
		return status;
	}
}
