package com.vailor.machina.application;

import com.vailor.machina.domain.machine.Job;
import java.util.Optional;

/** The items side of a processing machine, as the use case needs it. */
public interface Workbench {
	/** The job the current input asks for, if any. */
	Optional<Job> wantedJob();

	/** Whether the wanted job's whole result fits in the output. */
	boolean outputHasRoom();

	/** Swaps one job's input for its result, in one step. */
	void finishJob();
}
