package com.vailor.dread.domain;

/**
 * The habits of one kind of light-eater. Times are in seconds.
 *
 * @param bearable  the most block light it can stand in
 * @param drawTime  how long a flame gutters before it is out: the warning there is
 * @param between   from one flame to the next
 * @param mostSnuffed lights it puts out in one visit
 * @param recoilFor how long it stays back once light has driven it off
 * @param retreats  how often it can be driven back before it has had enough
 */
public record DouseProfile(int bearable, double drawTime, double between, int mostSnuffed, double recoilFor, int retreats) {
	public static final DouseProfile SNUFFWICK = new DouseProfile(7, 2.5, 5, 12, 8, 4);

	public DouseProfile {
		if (bearable < 0 || bearable > 14 || mostSnuffed < 0 || retreats < 1) {
			throw new IllegalArgumentException("some light must stop it, and it must give up some time");
		}
		if (!(drawTime > 0 && between > 0 && recoilFor > 0)) {
			throw new IllegalArgumentException("times must be positive");
		}
	}
}
