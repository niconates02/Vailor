package com.vailor.stonewake.domain.mossy;

/** What a healer has to give. It runs out after a while, and then it needs a pause: a help, not immortality. */
public final class Vigor {
	/** Half a heart each. */
	public static final int FULL = 10;
	/** Between two of them, so half a heart takes a second. */
	public static final int TICKS_A_TOUCH = 20;
	/** A tired one has its strength back after half a minute, so in the long run it heals more slowly than a beacon. */
	public static final int TICKS_TO_REGAIN_ONE = 60;

	private int left;
	private boolean tired;
	private int rested;

	public Vigor(int left, boolean tired) {
		this.left = Math.clamp(left, 0, FULL);
		this.tired = tired || this.left == 0;
	}

	public static Vigor full() {
		return new Vigor(FULL, false);
	}

	public int left() {
		return left;
	}

	/** Whether it gave all it had and is not yet whole again. */
	public boolean isTired() {
		return tired;
	}

	/** @return whether there was something to give */
	public boolean give() {
		if (tired) {
			return false;
		}
		rested = 0;
		tired = --left == 0;
		return true;
	}

	/** A tick in which it heals nobody. */
	public void rest() {
		if (left < FULL && ++rested >= TICKS_TO_REGAIN_ONE) {
			rested = 0;
			tired &= ++left < FULL;
		}
	}
}
