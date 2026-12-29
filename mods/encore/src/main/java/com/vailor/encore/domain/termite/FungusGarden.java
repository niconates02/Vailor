package com.vailor.encore.domain.termite;

/** Termites do not live on wood but on the mushrooms they grow on it, inside their mound. */
public final class FungusGarden {
	/** Chips of wood to one mushroom. */
	public static final int CHIPS = 4;

	private FungusGarden() {
	}

	/** @param chips already in there */
	public static int add(int chips) {
		return (chips + 1) % CHIPS;
	}

	/** Whether the chip after which so many are left made a mushroom grow. */
	public static boolean grew(int chips) {
		return chips == 0;
	}
}
