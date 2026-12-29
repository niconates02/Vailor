package com.vailor.dread.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Knows when one player has faced a horror and lived: it was after them, it came near, and then it was over. */
public final class Ordeal {
	/** Nearer than this, in blocks, it was a meeting and not a shape in the distance. */
	public static final double NEAR = 16;
	/** How long nothing more must come of it, in seconds. They break off and come back. */
	public static final double OVER_AFTER = 15;

	private final Map<Horror, Double> quietSince = new EnumMap<>(Horror.class);

	/**
	 * @param after how far away each horror is that is after the player at this moment
	 * @return the ones that are over
	 */
	public Set<Horror> pass(Map<Horror, Double> after, double seconds) {
		Set<Horror> over = EnumSet.noneOf(Horror.class);
		quietSince.replaceAll((horror, quiet) -> after.containsKey(horror) ? 0 : quiet + seconds);
		quietSince.forEach((horror, quiet) -> {
			if (quiet >= OVER_AFTER) {
				over.add(horror);
			}
		});
		quietSince.keySet().removeAll(over);
		after.forEach((horror, distance) -> {
			if (distance <= NEAR) {
				quietSince.put(horror, 0.0);
			}
		});
		return over;
	}
}
