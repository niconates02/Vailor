package com.vailor.wilds.domain.coast;

/**
 * How long a gull hangs behind a boat, and when it has forgotten that this one had nothing to give.
 *
 * @param since when it began, or -1 if it follows none
 * @param until when it may follow again
 */
public record BoatTrip(long since, long until) {
	private static final int FOLLOWS_FOR = 900;
	private static final int BORED_FOR = 6000;
	public static final BoatTrip NONE = new BoatTrip(-1, 0);

	public boolean mayFollow(long now) {
		return since < 0 ? now >= until : now - since < FOLLOWS_FOR;
	}

	public BoatTrip follow(long now) {
		return since < 0 ? new BoatTrip(now, 0) : this;
	}

	public BoatTrip leave(long now) {
		return since < 0 ? this : new BoatTrip(-1, now + BORED_FOR);
	}
}
