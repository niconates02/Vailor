package com.vailor.machina.domain.drive;

/**
 * What a source does to the shaft it holds.
 *
 * @param speed turns a minute it would run at, negative for the other way round
 * @param strength load it can turn at that speed
 */
public record Drive(double speed, double strength) {
	public Drive {
		if (speed == 0 || !Double.isFinite(speed) || !(strength > 0) || !Double.isFinite(strength)) {
			throw new IllegalArgumentException("a source needs a speed and some strength");
		}
	}
}
