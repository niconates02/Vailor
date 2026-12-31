package com.vailor.wilds.domain.coast;

/**
 * A tuna outswims everything, but not for long. Between two sprints it is no faster than what hunts it.
 *
 * @param began when the last one began
 */
public record Sprint(long began) {
	private static final int LASTS = 50;
	private static final int TIRED_FOR = 110;
	public static final Sprint NONE = new Sprint(Long.MIN_VALUE / 2);

	public boolean isOn(long now) {
		return now - began < LASTS;
	}

	public Sprint again(long now) {
		return now - began < LASTS + TIRED_FOR ? this : new Sprint(now);
	}
}
