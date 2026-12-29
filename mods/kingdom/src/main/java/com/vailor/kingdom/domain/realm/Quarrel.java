package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.person.Deed;
import java.util.UUID;

/**
 * Two people who are not speaking to each other. It ends when both are ready: after a while of their own
 * accord, sooner if a friend talks to one of them, or if the ruler hears them both.
 *
 * @param one who has something to complain about
 * @param over what the other did
 * @param about a word to it, such as what was eaten, or nothing
 * @param heard who has told the ruler: 1 for {@code one}, 2 for {@code other}, 3 for both
 * @param soothed whether a friend has talked them round
 */
public record Quarrel(UUID one, UUID other, Deed over, String about, long since, int heard, boolean soothed) {
	/** Most people have had enough of it by the next day. */
	static final long COOLS_IN = 20000;
	private static final int BOTH = 3;

	public boolean has(UUID who) {
		return one.equals(who) || other.equals(who);
	}

	public boolean isBetween(UUID a, UUID b) {
		return has(a) && has(b) && !a.equals(b);
	}

	public UUID otherThan(UUID who) {
		return one.equals(who) ? other : one;
	}

	Quarrel heardFrom(UUID who) {
		return new Quarrel(one, other, over, about, since, heard | (one.equals(who) ? 1 : 2), soothed);
	}

	Quarrel talkedRound() {
		return new Quarrel(one, other, over, about, since, heard, true);
	}

	public boolean isHeardFrom(UUID who) {
		return (heard & (one.equals(who) ? 1 : 2)) != 0;
	}

	public boolean isHeard() {
		return heard == BOTH;
	}

	/** @param grudge how long the one who was wronged holds on to things, 1 being usual */
	public boolean isReady(long now, double grudge) {
		return soothed || isHeard() || now - since >= COOLS_IN * Math.clamp(grudge, 0.3, 2.5);
	}
}
