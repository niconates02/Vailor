package com.vailor.dread.domain;

/**
 * The habits of one kind of procession. Times are in seconds.
 *
 * @param roadTime   how long it is on its road when nobody is in its way
 * @param turnTime   how long the lanterns only look, before it follows: the warning there is
 * @param patience   how long somebody may stand in its way before that counts
 * @param betweenTolls how long it leaves somebody alone after reaching them
 * @param gentleTolls  how often being reached takes warmth alone, before it hurts
 */
public record ProcessionProfile(double roadTime, double turnTime, double patience, double betweenTolls, int gentleTolls) {
	public static final ProcessionProfile CORTEGE = new ProcessionProfile(70, 3, 1.5, 3, 2);

	public ProcessionProfile {
		if (!(roadTime > 0 && turnTime > 0 && patience > 0 && betweenTolls > 0)) {
			throw new IllegalArgumentException("times must be positive");
		}
		if (gentleTolls < 1) {
			throw new IllegalArgumentException("the first time must not hurt");
		}
	}
}
