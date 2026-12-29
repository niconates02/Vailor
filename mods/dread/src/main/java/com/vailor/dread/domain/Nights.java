package com.vailor.dread.domain;

/** Which nights a visitor stays away, so that a visit stays something that hardly ever happens. */
public final class Nights {
	private Nights() {
	}

	/**
	 * Whether a visit tonight would come too soon after the last: never twice in a night, and never two nights in a row.
	 *
	 * @param last the night of the last visit, counted like days
	 */
	public static boolean isTooSoon(long last, long tonight) {
		// Somebody may have turned the clock back. That does not keep it away until it has caught up.
		return tonight >= last && tonight - last <= 1;
	}
}
