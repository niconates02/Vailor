package com.vailor.household.domain;

/** The ground an elf looks after: everything not too far from its nook. */
public record Base(Spot nook) {
	public static final int REACH = 32;
	public static final int REACH_UP = 24;

	public boolean contains(Spot spot) {
		return Math.abs(spot.x() - nook.x()) <= REACH && Math.abs(spot.z() - nook.z()) <= REACH && Math.abs(spot.y() - nook.y()) <= REACH_UP;
	}
}
