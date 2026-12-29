package com.vailor.dread.domain;

/**
 * The manners of one kind of visitor. Times are in seconds.
 *
 * @param knocks       knocks in one round
 * @param rounds       how often it tries before it leaves
 * @param settle       from its arrival to the first knock
 * @param betweenKnocks from one knock to the next in a round
 * @param pause        after each round, the last one too
 * @param comesFor     how long it looks for a way to the door
 * @param shyFor       how long it bears being seen at the door
 * @param looms        how long it stands there before it comes in
 * @param staysFor     the longest it stays once it is in
 * @param shutOutAfter how long there must be no way to its player before it gives up
 * @param strongLight  the block light it cannot bear
 * @param bearsLight   how long it bears it all the same
 * @param blows        how many blows drive it out
 * @param leavesFor    the longest it takes to leave
 */
public record VisitProfile(int knocks, int rounds, double settle, double betweenKnocks, double pause, double comesFor,
		double shyFor, double looms, double staysFor, double shutOutAfter, int strongLight, double bearsLight, int blows, double leavesFor) {
	public static final VisitProfile LATCHWIGHT = new VisitProfile(3, 3, 3, 1.25, 16, 60, 6, 1, 60, 0.75, 12, 1, 3, 10);

	public VisitProfile {
		if (knocks < 1 || rounds < 1 || blows < 1) {
			throw new IllegalArgumentException("it must knock, and blows must count");
		}
		if (!(0 < betweenKnocks && betweenKnocks < pause && settle > 0)) {
			throw new IllegalArgumentException("a round must be told from the pause after it");
		}
		if (!(comesFor > 0 && shyFor > 0 && 0 < looms && looms < staysFor && shutOutAfter > 0 && bearsLight > 0 && leavesFor > 0)) {
			throw new IllegalArgumentException("times must be positive");
		}
		if (strongLight < 1 || strongLight > 15) {
			throw new IllegalArgumentException("light runs from 0 to 15");
		}
	}

	int allKnocks() {
		return knocks * rounds;
	}

	double timeIn(VisitStage stage) {
		return switch (stage) {
			case COMING -> comesFor;
			case WAITING -> settle;
			case LET_IN -> staysFor;
			case LEAVING -> leavesFor;
		};
	}
}
