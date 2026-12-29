package com.vailor.kingdom.domain.person;

/**
 * What someone did for the safety of the town.
 *
 * @param watches shifts they were really out for
 * @param beaten monsters they brought down
 * @param saved people they got out of danger or back on their feet
 * @param shift the last shift they were seen on watch in, and {@code watched} for how many ticks of it
 */
public record Service(int watches, int beaten, int saved, long shift, int watched) {
	public static final Service NONE = new Service(0, 0, 0, -1, 0);
	/** Half of a shift. Less than this is not a watch. */
	static final int A_WATCH = 5000;
	/** Day and night change at dawn and dusk. */
	private static final long SHIFT = 12000;

	/** @param dayTime ticks since the first dawn */
	public Service onWatch(int ticks, long dayTime) {
		long now = Math.floorDiv(dayTime, SHIFT);
		int before = now == shift ? watched : 0;
		boolean done = before < A_WATCH && before + ticks >= A_WATCH;
		return new Service(watches + (done ? 1 : 0), beaten, saved, now, before + ticks);
	}

	public Service beat() {
		return new Service(watches, beaten + 1, saved, shift, watched);
	}

	public Service rescued() {
		return new Service(watches, beaten, saved + 1, shift, watched);
	}
}
