package com.vailor.dread.domain;

import java.util.Optional;
import java.util.function.DoubleSupplier;

/**
 * When a frightened player hears something that is not there, and what. Seldom, never twice the same in a row, and
 * never a knock, a bubble or a creature: those mean something in this mod, and must stay true.
 */
public final class Phantoms {
	public enum Phantom {
		/** One step behind them, on the ground they stand on. */
		STEP,
		/** A door closes somewhere. */
		DOOR,
		/** Their own last sound comes back. */
		ECHO
	}

	static final int SHORTEST_WAIT = 45 * 20;
	static final int LONGEST_WAIT = 120 * 20;

	private int wait = -1;
	private Phantom last;

	/** Once a tick. @param random from 0 up to but not including 1 */
	public Optional<Phantom> tick(boolean hearsThings, DoubleSupplier random) {
		if (wait < 0) {
			wait = SHORTEST_WAIT + (int) ((LONGEST_WAIT - SHORTEST_WAIT) * random.getAsDouble());
		}
		// Calm holds the time still, so that going in and out of fear never brings two close together.
		if (!hearsThings || --wait > 0) {
			return Optional.empty();
		}
		wait = -1;
		Phantom[] all = Phantom.values();
		int pick = (int) (random.getAsDouble() * (last == null ? all.length : all.length - 1));
		last = all[last != null && pick >= last.ordinal() ? pick + 1 : pick];
		return Optional.of(last);
	}
}
