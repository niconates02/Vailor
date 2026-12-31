package com.vailor.wilds.domain.drylife;

import java.util.UUID;

/** Two who stay together for life. Times are game time. */
public record PairBond(UUID mate, long seenAt) {
	/** Three days without a sign, and it looks for another. */
	public static final long HOPES_FOR = 72_000;

	public PairBond seen(long now) {
		return new PairBond(mate, now);
	}

	public boolean isGivenUp(long now) {
		return now - seenAt > HOPES_FOR;
	}
}
