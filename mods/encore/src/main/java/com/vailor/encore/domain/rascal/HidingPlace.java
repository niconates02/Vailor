package com.vailor.encore.domain.rascal;

/**
 * A place a rascal might run to.
 *
 * @param walkable whether one can walk there and back from where the seeker stands, upright
 * @param fromSeeker in blocks
 * @param inSight whether the seeker sees it from where they stand
 */
public record HidingPlace(boolean walkable, double fromSeeker, boolean inSight) {
	public static final double NEAREST = 6;
	public static final double FARTHEST = 22;

	public boolean isFair() {
		return walkable && !inSight && fromSeeker >= NEAREST && fromSeeker <= FARTHEST;
	}
}
