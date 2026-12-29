package com.vailor.kingdom.domain.mind;

/**
 * The most pressing danger someone knows of.
 *
 * @param distance in blocks
 * @param strength how much of a match it is, 1 being a zombie
 * @param untouchable whether it is someone nobody raises a hand against, such as a player
 */
public record Threat(double distance, double strength, boolean untouchable) {
	public Threat(double distance, double strength) {
		this(distance, strength, false);
	}
}
