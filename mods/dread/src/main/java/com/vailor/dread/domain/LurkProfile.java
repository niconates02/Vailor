package com.vailor.dread.domain;

/**
 * The temperament of one kind of lurker. Certainty runs from 0 to 100, distances are in blocks and
 * times in seconds.
 *
 * @param clearNoise  certainty gained from the loudest and nearest noise there can be
 * @param fade        certainty lost each second
 * @param stirAt      certainty that wakes it, and below which it gives up the approach
 * @param closeAt     certainty that sets it moving
 * @param afterSlam   the most certainty it has left once it has struck
 * @param strikeRange how near the spot it must be to rear up
 * @param riseTime    from the first movement to the blow: the time there is to get away
 * @param gatherTime  how long it lies there afterwards
 * @param driesIn     how long it lasts out of water
 * @param hideTime    how long it stays under once driven off
 */
public record LurkProfile(double clearNoise, double fade, double stirAt, double closeAt, double afterSlam,
		double strikeRange, double riseTime, double gatherTime, double driesIn, double hideTime) {
	public static final double CERTAIN = 100;
	public static final LurkProfile UNDERMIRE = new LurkProfile(100, 6, 15, 60, 30, 3, 1.25, 2.5, 8, 12);

	public LurkProfile {
		if (!(0 < stirAt && stirAt < closeAt && closeAt <= CERTAIN && 0 <= afterSlam && afterSlam < closeAt)) {
			throw new IllegalArgumentException("it must stir before it moves, and calm down after a blow");
		}
		if (!(clearNoise > 0 && fade > 0 && strikeRange > 0)) {
			throw new IllegalArgumentException("it must be able to hear, forget and reach");
		}
		if (!(riseTime > 0 && gatherTime > 0 && driesIn > 0 && hideTime > 0)) {
			throw new IllegalArgumentException("times must be positive");
		}
	}

	double timeIn(LurkStage stage) {
		return switch (stage) {
			case RISING -> riseTime;
			case SPENT -> gatherTime;
			case RETREATING -> hideTime;
			case SETTLED, LISTENING, CLOSING -> 0;
		};
	}
}
