package com.vailor.stonewake.domain.hay;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who is on the way to which place, so that two never go for the same one. A claim nobody gives back runs out. */
public final class Claims<P> {
	private static final int LASTS = 400;
	private static final int MANY = 256;

	private record Claim(UUID who, long until) {
	}

	private final Map<P, Claim> claims = new HashMap<>();

	public boolean isOpen(P place, UUID who, long now) {
		Claim claim = claims.get(place);
		return claim == null || claim.until <= now || claim.who.equals(who);
	}

	/** @return whether the place is now theirs */
	public boolean take(P place, UUID who, long now) {
		if (!isOpen(place, who, now)) {
			return false;
		}
		if (claims.size() >= MANY) {
			claims.values().removeIf(claim -> claim.until <= now);
		}
		claims.put(place, new Claim(who, now + LASTS));
		return true;
	}

	public void clear() {
		claims.clear();
	}

	public void giveBack(P place, UUID who) {
		claims.computeIfPresent(place, (where, claim) -> claim.who.equals(who) ? null : claim);
	}
}
