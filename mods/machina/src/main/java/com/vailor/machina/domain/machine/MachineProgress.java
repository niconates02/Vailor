package com.vailor.machina.domain.machine;

import java.util.Optional;

/**
 * Progress through one job. It advances only with input, output room and a turning shaft, as fast as
 * the shaft turns. A still shaft or a full output pauses it; removing or changing the input starts over.
 */
public final class MachineProgress {
	private String recipe = "";
	private double workDone;

	/** @param speed turns a minute of the machine's shaft, either way round */
	public MachineStatus advance(Optional<Job> wanted, boolean outputHasRoom, double speed) {
		if (wanted.isEmpty()) {
			restore("", 0);
			return MachineStatus.NO_INPUT;
		}
		Job job = wanted.get();
		if (!job.recipe().equals(recipe)) {
			restore(job.recipe(), 0);
		}
		if (!outputHasRoom) {
			return MachineStatus.OUTPUT_FULL;
		}
		if (speed == 0) {
			return MachineStatus.NOT_TURNING;
		}
		workDone += Math.abs(speed);
		if (workDone < job.work()) {
			return MachineStatus.WORKING;
		}
		workDone = 0;
		return MachineStatus.FINISHED;
	}

	public void restore(String recipe, double workDone) {
		this.recipe = recipe;
		this.workDone = Double.isFinite(workDone) ? Math.max(0, workDone) : 0;
	}

	public String recipe() {
		return recipe;
	}

	public double workDone() {
		return workDone;
	}
}
