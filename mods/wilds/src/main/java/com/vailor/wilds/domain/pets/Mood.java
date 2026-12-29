package com.vailor.wilds.domain.pets;

/**
 * How a pet feels. It has good moments and ordinary ones, never worse: nothing is held against an
 * owner who was away. Times are game ticks.
 *
 * @param cheerfulUntil end of its present good mood
 * @param ownerSeen     when its owner was last close by
 */
public record Mood(long cheerfulUntil, long ownerSeen) {
	/** An absence worth a welcome. */
	static final int MISSED_AFTER = 6000;

	public static Mood ordinary(long now) {
		return new Mood(0, now);
	}

	public boolean isCheerful(long now) {
		return now < cheerfulUntil;
	}

	/** Several good things at once do not add up. */
	public Mood pleased(long now, int ticks) {
		return new Mood(Math.max(cheerfulUntil, now + ticks), ownerSeen);
	}

	public boolean isReunion(long now) {
		return now - ownerSeen >= MISSED_AFTER;
	}

	public Mood seesOwner(long now) {
		return new Mood(cheerfulUntil, now);
	}
}
