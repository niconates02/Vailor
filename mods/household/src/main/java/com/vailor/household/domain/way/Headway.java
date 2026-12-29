package com.vailor.household.domain.way;

/** Tells somebody on foot who gets nowhere from somebody who merely goes around a corner. */
public final class Headway {
	public static final int PATIENCE = 60;
	private static final double A_STEP = 0.5;

	private double left = Double.MAX_VALUE;
	private int sinceNearer;

	/** @return false once they have come no nearer for so long that it is no use */
	public boolean goesOn(double stillToGo) {
		if (stillToGo < left - A_STEP) {
			left = stillToGo;
			sinceNearer = 0;
			return true;
		}
		return ++sinceNearer <= PATIENCE;
	}
}
