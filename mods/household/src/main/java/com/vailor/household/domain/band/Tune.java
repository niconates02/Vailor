package com.vailor.household.domain.band;

import java.util.List;

/** What they play at night: slow, five notes to the octave, and always the same three. */
public final class Tune {
	/** Ticks from one beat to the next. */
	public static final int BEAT = 7;
	private static final int REST = -1;
	private static final int MIDDLE = 12;
	/** Half tones from the lowest note there is. */
	private static final List<int[]> ALL = List.of(
			new int[] {7, REST, 10, 12, REST, 10, 7, REST, 5, REST, 7, REST, REST, 3, 5, REST, 7, REST, REST, 0, REST, 3, REST, 0},
			new int[] {12, REST, REST, 15, REST, 12, 10, REST, 7, REST, REST, REST, 10, REST, 7, 5, REST, 3, REST, REST, 5, REST, 7, REST, 0},
			new int[] {3, 5, 7, REST, 7, REST, 10, REST, REST, 7, 5, REST, 3, REST, REST, REST, 0, 3, 5, REST, 5, REST, 3, REST, 0});

	private Tune() {
	}

	/** @param which any number that is always the same for one band */
	public static int beats(int which) {
		return tune(which).length;
	}

	/** @return how much faster than itself a sound is played to give this note, or 0 for silence */
	public static float pitch(int which, int beat) {
		int note = tune(which)[beat];
		return note == REST ? 0 : (float) Math.pow(2, (note - MIDDLE) / 12.0);
	}

	private static int[] tune(int which) {
		return ALL.get(Math.floorMod(which, ALL.size()));
	}
}
