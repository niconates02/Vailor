package com.vailor.machina.domain.forge;

/**
 * How much faster a fire burns with air blown into it. Counted in whole extra ticks of the fire, so
 * the work done and the fuel burnt always rise together.
 */
public final class Draught {
	/** Turns a minute that make a fire work twice as fast. */
	public static final double SPEED_TO_DOUBLE = 32;
	/** However fast the bellows go, a fire takes no more air than this. */
	public static final int MOST_EXTRA = 2;

	private double left;

	/**
	 * One tick of blowing.
	 *
	 * @param speed turns a minute of the shaft, either way round
	 * @return how many extra ticks the fire lives through now
	 */
	public int blow(double speed) {
		left += Math.min(MOST_EXTRA, Math.abs(speed) / SPEED_TO_DOUBLE);
		int whole = (int) left;
		left -= whole;
		return whole;
	}
}
