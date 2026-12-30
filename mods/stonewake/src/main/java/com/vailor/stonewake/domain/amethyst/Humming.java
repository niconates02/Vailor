package com.vailor.stonewake.domain.amethyst;

/** When it hums: often with an elf in sight, otherwise now and then. */
public final class Humming {
	public static final int HUMS_FOR = 45;
	public static final int PAUSE_WITH_AN_ELF = 80;
	public static final int PAUSE = 600;

	private boolean hums;
	private int ticks;

	public boolean hums() {
		return hums;
	}

	/** One tick. @return whether it begins to hum */
	public boolean pass(boolean elf, boolean awake) {
		ticks++;
		if (!awake) {
			hums = false;
			ticks = 0;
		} else if (hums) {
			if (ticks >= HUMS_FOR) {
				hums = false;
				ticks = 0;
			}
		} else if (ticks >= (elf ? PAUSE_WITH_AN_ELF : PAUSE)) {
			hums = true;
			ticks = 0;
			return true;
		}
		return false;
	}
}
