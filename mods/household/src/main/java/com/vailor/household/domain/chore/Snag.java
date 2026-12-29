package com.vailor.household.domain.chore;

import com.vailor.household.domain.Spot;
import org.jspecify.annotations.Nullable;

/**
 * Why a chore is not being done just now.
 *
 * @param at the place it is about
 * @param item the thing it is about, or nothing
 */
public record Snag(Why why, @Nullable Spot at, String item) {
	public enum Why {
		/** These are nobody's fault: there is simply nothing to do. */
		NOTHING_THERE, ENOUGH, NOTHING_RIPE, BUSY,
		/** These want somebody to do something. */
		FULL, GONE, LOCKED, FORBIDDEN, NO_WAY, NO_FUEL, NOTHING_FITS, HANDS_OFF, NOT_LOADED, TOO_FAR, LACKING, GOES_ROUND, NO_RECIPE, NO_LARDER, NO_NOOK;

		public boolean isTrouble() {
			return ordinal() >= FULL.ordinal();
		}
	}

	public Snag(Why why, @Nullable Spot at) {
		this(why, at, "");
	}
}
