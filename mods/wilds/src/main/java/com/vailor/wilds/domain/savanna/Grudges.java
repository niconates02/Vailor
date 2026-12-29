package com.vailor.wilds.domain.savanna;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who hurt an elephant or one of its family, and until when that is held against them. Times are game time. */
public final class Grudges {
	/** Three days. */
	public static final long LASTS = 72000;
	private final Map<UUID, Long> until = new HashMap<>();

	public Grudges(Map<UUID, Long> remembered) {
		until.putAll(remembered);
	}

	/** A new hurt starts the time again. */
	public void remember(UUID culprit, long now) {
		until.put(culprit, now + LASTS);
	}

	public boolean holdsAgainst(UUID someone, long now) {
		return until.getOrDefault(someone, 0L) > now;
	}

	/** What is worth saving. */
	public Map<UUID, Long> stillHeld(long now) {
		until.values().removeIf(end -> end <= now);
		return Map.copyOf(until);
	}
}
