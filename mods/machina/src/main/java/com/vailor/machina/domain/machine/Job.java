package com.vailor.machina.domain.machine;

import java.util.Objects;

/** The work one recipe asks of a machine. {@code recipe} identifies it across saves. */
public record Job(String recipe, int turns) {
	/** Progress is counted in speed times ticks, which stays exact for every gearing. */
	public static final int WORK_PER_TURN = 60 * 20;

	public Job {
		Objects.requireNonNull(recipe, "recipe");
		if (turns <= 0) {
			throw new IllegalArgumentException("a job needs at least one turn");
		}
	}

	public int work() {
		return turns * WORK_PER_TURN;
	}
}
