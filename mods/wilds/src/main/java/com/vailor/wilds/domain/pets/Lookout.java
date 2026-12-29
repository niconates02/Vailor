package com.vailor.wilds.domain.pets;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Calls out each kind of danger once when it comes near, and again only after a while. */
public final class Lookout {
	static final int REPEAT_AFTER = 300;
	static final int BREATH = 30;

	/** Something dangerous. {@code kind} is any name that tells kinds apart. */
	public record Sighting(String kind, double distance) {
	}

	private final Map<String, Long> lastSeen = new HashMap<>();
	private final Map<String, Long> lastCalled = new HashMap<>();
	private long quietUntil = Long.MIN_VALUE;

	/** The kind to call out now, the nearest first. Report everything in range each time. */
	public Optional<String> notice(long now, Collection<Sighting> inRange) {
		Optional<String> call = now < quietUntil ? Optional.empty() : inRange.stream()
				.sorted(Comparator.comparingDouble(Sighting::distance)).map(Sighting::kind)
				.filter(kind -> isNews(kind, now)).findFirst();
		for (Sighting sighting : inRange) {
			lastSeen.put(sighting.kind(), now);
		}
		call.ifPresent(kind -> {
			lastCalled.put(kind, now);
			quietUntil = now + BREATH;
		});
		lastSeen.values().removeIf(seen -> now - seen > REPEAT_AFTER);
		lastCalled.keySet().retainAll(lastSeen.keySet());
		return call;
	}

	private boolean isNews(String kind, long now) {
		Long called = lastCalled.get(kind);
		return called == null || now - called >= REPEAT_AFTER;
	}
}
