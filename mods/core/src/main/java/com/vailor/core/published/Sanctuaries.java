package com.vailor.core.published;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Answers "is this place protected?" for every context. The context that owns the protection
 * answers from its own records, so nobody else keeps a copy that could go stale.
 */
public final class Sanctuaries {
	private final List<Predicate<WorldPosition>> providers = new CopyOnWriteArrayList<>();

	public void add(Predicate<WorldPosition> protects) {
		providers.add(protects);
	}

	public boolean protects(WorldPosition place) {
		for (Predicate<WorldPosition> provider : providers) {
			if (provider.test(place)) {
				return true;
			}
		}
		return false;
	}
}
