package com.vailor.refrain.domain;

import java.util.List;
import java.util.random.RandomGenerator;

/** What a gray allay thinks of those who are worth watching: whom it goes to, how soon it has seen enough, and when it feels better. */
public final class Interest {
	/** As far as this it notices somebody, and a little farther it lets them go. */
	public static final int NOTICES = 16;
	public static final int LOSES = 22;
	/** How far a wild one goes along from where it appeared. Beyond {@link Rarity#TAKEN} it would count as somebody's. */
	public static final int GOES_ALONG = 32;
	/** So many at most watch one. */
	public static final int CROWD = 2;
	/** How often it looks about for somebody, and how often it looks whether it still hovers in a good place. */
	public static final int LOOKS_EVERY = 20;
	public static final int MOVES_EVERY = 10;
	/** Between two jobs, somebody who worked just now is still at work. */
	public static final int A_BREATHER = 100;
	/** After so long it has seen enough of somebody at work. Of somebody idle it has seen enough so many times sooner. */
	public static final int ENOUGH = 1200;
	public static final int DULL = 4;
	/** For so long at least it then goes its own ways, and for up to twice as long. */
	public static final int RESTS = 400;
	/** So long it tries to come near before it gives up. */
	public static final int TRIES = 200;

	/** Somebody it could watch. @param watchers how many others watch them already */
	public record Sight(boolean works, boolean sleeps, double far, int watchers) {
		boolean isWorthIt() {
			return !sleeps && far <= NOTICES && watchers < CROWD;
		}
	}

	private long lastLook;
	private long workedAt;
	private boolean hasWorked;
	private int seen;
	private long restsUntil = Long.MIN_VALUE;

	/** Who works comes before who does not, then who is nearer. @return where in the list, or -1 for nobody */
	public static int choose(List<Sight> sights) {
		int best = -1;
		for (int i = 0; i < sights.size(); i++) {
			Sight sight = sights.get(i);
			if (sight.isWorthIt() && (best < 0 || isBetter(sight, sights.get(best)))) {
				best = i;
			}
		}
		return best;
	}

	private static boolean isBetter(Sight one, Sight other) {
		return one.works != other.works ? one.works : one.far < other.far;
	}

	public boolean looksAbout(long now) {
		return now >= restsUntil;
	}

	/** Somebody new. What it has seen of others today still counts, or it would never tire of a house full of them. */
	public void begins(long now) {
		lastLook = now;
		hasWorked = false;
	}

	/** @return whether it goes on watching. If not, it rests. */
	public boolean goesOn(Sight sight, long now, RandomGenerator dice) {
		if (sight.works) {
			workedAt = now;
			hasWorked = true;
		}
		// A clock can be set, and a land can sleep.
		int passed = (int) Math.clamp(now - lastLook, 0, LOOKS_EVERY);
		lastLook = now;
		seen += isAtWork(now) ? passed : DULL * passed;
		if (sight.sleeps || sight.far > LOSES) {
			return false;
		}
		if (seen >= ENOUGH) {
			rests(now, dice);
			return false;
		}
		return true;
	}

	public void rests(long now, RandomGenerator dice) {
		seen = 0;
		restsUntil = now + RESTS + dice.nextInt(RESTS + 1);
	}

	/** There was no way to them just now. That is no reason to rest. */
	public void triesLater(long now) {
		restsUntil = now + A_BREATHER / 2;
	}

	/** Whether the one it watches works, or did so just now. */
	public boolean isAtWork(long now) {
		return hasWorked && now - workedAt < A_BREATHER;
	}
}
