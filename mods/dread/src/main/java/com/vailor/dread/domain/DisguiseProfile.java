package com.vailor.dread.domain;

/**
 * The temperament of one kind of disguised creature. Distances are in blocks, times in seconds.
 *
 * @param visitRange how near it drifts to a player before it is content to stand about
 * @param visitEvery how long it leaves between visits
 * @param shedRange  how near a player must be before it drops the shape by itself
 * @param shedAt     dread that lets it drop the shape by itself
 * @param shedTime   how long that takes, which is the player's head start
 * @param blows      how many it lands before it breaks off
 * @param loseRange  beyond this a hunted player has got away
 * @param hideRange  how far from the player it must be before it changes shape
 * @param rest       the least time between breaking off and wearing another shape
 */
public record DisguiseProfile(double visitRange, double visitEvery, double shedRange, double shedAt, double shedTime,
		int blows, double loseRange, double hideRange, double rest) {
	public static final DisguiseProfile SEMBLANT = new DisguiseProfile(10, 90, 12, 60, 2, 3, 40, 20, 30);

	public DisguiseProfile {
		if (!(0 < visitRange && visitRange < loseRange && 0 < shedRange && shedRange < loseRange && 0 < hideRange)) {
			throw new IllegalArgumentException("a player it reaches must not count as having got away");
		}
		if (!(0 < shedAt && shedAt <= Dread.MAX)) {
			throw new IllegalArgumentException("it must leave calm players alone");
		}
		if (!(shedTime > 0 && visitEvery >= 0 && rest >= 0 && blows > 0)) {
			throw new IllegalArgumentException("shedding must take time and a hunt at least one blow");
		}
	}

	double longest(DisguiseStage stage) {
		return switch (stage) {
			case WORN -> visitEvery;
			case SHEDDING -> shedTime;
			case HUNTING -> 0;
			case SLIPPING_AWAY -> rest;
		};
	}
}
