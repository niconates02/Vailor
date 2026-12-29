package com.vailor.encore.domain.golem;

import java.util.random.RandomGenerator;

/**
 * The day of a statue: it stands still, wakes up when there is somebody to see it, goes for a walk and
 * comes back to exactly where it was.
 */
public final class StatueLife {
	/** What a statue must do that the clock alone cannot decide. */
	public enum Event {
		NONE,
		/** It could not find its way back in time and has to be put there. */
		LOST
	}

	private final StatueTimes times;
	private final RandomGenerator random;
	private StatueStage stage;
	private int ticksLeft;

	public StatueLife(StatueTimes times, RandomGenerator random) {
		this.times = times;
		this.random = random;
		enter(StatueStage.STILL);
	}

	/** Picks up where a saved one left off. */
	public void resume(StatueStage saved, int savedTicks) {
		stage = saved;
		ticksLeft = Math.clamp(savedTicks, 0, times.longest(saved));
	}

	public StatueStage stage() {
		return stage;
	}

	public int ticksLeft() {
		return ticksLeft;
	}

	public boolean isAwake() {
		return stage != StatueStage.STILL;
	}

	/** Somebody tapped it on the shoulder. */
	public void wake() {
		if (stage == StatueStage.STILL) {
			enter(StatueStage.WAKING);
		}
	}

	/**
	 * @param company somebody is near enough to see it
	 * @param atHome  it stands on its spot
	 */
	public Event tick(boolean company, boolean atHome) {
		if (stage == StatueStage.STILL && !company) {
			return Event.NONE;
		}
		if (stage == StatueStage.RETURNING && atHome) {
			enter(StatueStage.SETTLING);
			return Event.NONE;
		}
		if (ticksLeft > 0) {
			ticksLeft--;
			return Event.NONE;
		}
		switch (stage) {
			case STILL -> enter(StatueStage.WAKING);
			case WAKING -> enter(StatueStage.OUT);
			case OUT -> enter(StatueStage.RETURNING);
			case RETURNING -> {
				enter(StatueStage.SETTLING);
				return Event.LOST;
			}
			case SETTLING -> enter(StatueStage.STILL);
		}
		return Event.NONE;
	}

	private void enter(StatueStage next) {
		stage = next;
		ticksLeft = times.in(next, random);
	}
}
