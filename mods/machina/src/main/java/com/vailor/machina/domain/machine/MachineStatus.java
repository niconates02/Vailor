package com.vailor.machina.domain.machine;

/** What a machine did this tick, and if nothing, why. Order is synced to the screen by index. */
public enum MachineStatus {
	NO_INPUT,
	OUTPUT_FULL,
	NOT_TURNING,
	WORKING,
	/** The last tick of a job: its result is due now. */
	FINISHED;

	public boolean active() {
		return this == WORKING || this == FINISHED;
	}

	/** Whether the machine would work if its shaft turned. It loads the shaft exactly then. */
	public boolean ready() {
		return this != NO_INPUT && this != OUTPUT_FULL;
	}
}
