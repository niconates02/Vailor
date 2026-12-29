package com.vailor.wilds.domain.pets;

/** The skin of a chameleon: a colour, as 0xRRGGBB, that creeps towards the colour of its surroundings. */
public final class Tint {
	/** An easy-going green, for when there is nothing to match. */
	public static final int AT_EASE = 0x6FA84A;
	/** Share of the way it goes in one step. */
	static final float STEP = 0.2F;
	/** It never gets darker than this, or its face could not be made out. */
	static final int DARKEST = 0x38;

	private Tint() {
	}

	private static int channel(int colour, int shift) {
		return colour >> shift & 0xFF;
	}

	/** What it can manage of a colour. */
	public static int within(int colour) {
		int result = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			result |= Math.max(DARKEST, channel(colour, shift)) << shift;
		}
		return result;
	}

	/** One step nearer. Arrives after some twenty steps, and then stands still. */
	public static int towards(int now, int wanted) {
		int result = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int from = channel(now, shift);
			int gap = channel(wanted, shift) - from;
			int step = Math.round(gap * STEP);
			result |= from + (step == 0 ? Integer.signum(gap) : step) << shift;
		}
		return result;
	}
}
