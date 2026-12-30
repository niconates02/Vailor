package com.vailor.machina.domain.gremlin;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What came out of which kind of machine. It never goes into the same kind again, or a saw would turn every log of the
 * house into sticks. Another kind of machine may have it: so goods go through a whole workshop.
 */
public final class Handiwork {
	private static final int REMEMBERS = 64;
	private static final String BETWEEN = " ";

	private final Set<String> made = new LinkedHashSet<>();

	public void remember(String machine, String item) {
		String entry = machine + BETWEEN + item;
		made.remove(entry);
		made.add(entry);
		if (made.size() > REMEMBERS) {
			made.remove(made.iterator().next());
		}
	}

	public boolean isFrom(String machine, String item) {
		return made.contains(machine + BETWEEN + item);
	}

	public List<String> entries() {
		return List.copyOf(made);
	}

	public void restore(Collection<String> entries) {
		made.clear();
		entries.stream().limit(REMEMBERS).forEach(made::add);
	}
}
