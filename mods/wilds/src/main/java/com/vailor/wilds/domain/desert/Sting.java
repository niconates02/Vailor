package com.vailor.wilds.domain.desert;

/** A scorpion's patience. Being touched uses it up fast, being cornered slowly, being left alone restores it. */
public final class Sting {
	/** Blocks. Someone this near who does not go away has it cornered. */
	public static final double CORNERED_WITHIN = 1.6;
	static final int LIMIT = 30;
	static final int TOUCHED = 3;
	/** From here on its tail is up. */
	static final int WARNS_FROM = 5;

	private int pressure;

	/** One tick passes. True when it stings. */
	public boolean tick(boolean touched, boolean near) {
		pressure = Math.max(0, pressure + (touched ? TOUCHED : near ? 1 : -2));
		return pressure >= LIMIT;
	}

	public boolean warns() {
		return pressure >= WARNS_FROM;
	}

	public boolean isAtEase() {
		return pressure == 0;
	}
}
