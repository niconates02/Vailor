package com.vailor.dread.domain;

import java.util.HashMap;
import java.util.Map;

/**
 * Who had their eyes on a player a moment ago. Some things look away as soon as they are looked at, so
 * a glance has to outlast itself for anyone to turn round and catch it.
 *
 * @param <K> how the game tells watchers apart
 */
public final class LastLooks<K> {
	/** Long enough to turn round in, in ticks. */
	public static final int REMEMBERED_FOR = 60;

	private final Map<K, Long> lastSeenLooking = new HashMap<>();

	public void looked(K watcher, long now) {
		lastSeenLooking.put(watcher, now);
	}

	public boolean wasLooking(K watcher, long now) {
		Long at = lastSeenLooking.get(watcher);
		return at != null && now - at <= REMEMBERED_FOR;
	}

	/** Drops everyone whose last look is too long ago to matter. */
	public void forgetOld(long now) {
		lastSeenLooking.values().removeIf(at -> now - at > REMEMBERED_FOR);
	}

	public void clear() {
		lastSeenLooking.clear();
	}
}
