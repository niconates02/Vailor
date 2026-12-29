package com.vailor.encore.domain.barnacle;

/** How hard the tongue pulls, and what ends it. */
public final class TonguePull {
	/**
	 * Added to the speed of its victim each tick. Someone who swims adds 0.0196 and so gets away without any gear,
	 * slowly. Someone who does nothing is drawn in at more than one block a second.
	 */
	public static final double STRENGTH = 0.016;
	/** The tongue tears when stretched this far. */
	public static final double TEARS_AT = TongueLash.REACH + 3;
	/** From the mouth: near enough to bite. */
	public static final double BITES_AT = 1.9;
	/** Damage the tongue takes before it is cut: one blow of a stone sword, or five of a fist. */
	public static final float TOUGHNESS = 5;
	/** A blow this hard to the barnacle itself makes it let go as well. */
	public static final float STARTLED_BY = 4;

	public enum Outcome { PULLS, BITES, TEARS }

	private TonguePull() {
	}

	/** @param wayIsClear whether no block is between mouth and victim: it never pulls through one */
	public static Outcome of(double distance, boolean wayIsClear) {
		if (!wayIsClear || distance > TEARS_AT) {
			return Outcome.TEARS;
		}
		return distance <= BITES_AT ? Outcome.BITES : Outcome.PULLS;
	}
}
