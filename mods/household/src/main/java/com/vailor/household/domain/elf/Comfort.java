package com.vailor.household.domain.elf;

/** How good a home a nook is. */
public record Comfort(boolean roofed, boolean lit, boolean roomInFront) {
	public static final Comfort NONE = new Comfort(false, false, false);

	/** From 0 to 1. A roof counts for as much as all the rest. */
	public double worth() {
		return (roofed ? 0.5 : 0) + (lit ? 0.25 : 0) + (roomInFront ? 0.25 : 0);
	}
}
