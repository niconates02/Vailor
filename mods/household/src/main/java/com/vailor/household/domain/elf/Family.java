package com.vailor.household.domain.elf;

/** How a household grows from within. All times are in ticks. */
public final class Family {
	public static final int CHILDHOOD = 2 * Day.LENGTH;
	/** Between one young elf and the next. */
	public static final int REST = 2 * Day.LENGTH;
	/** How long two who court try to come to each other, and how long they go about their work before they try again. */
	public static final int TRIES_FOR = 600;
	public static final int TRIES_AGAIN_AFTER = 1200;
	/** More than so many do not live in one place, the young ones counted. It is as many as a world can well bear. */
	public static final int MOST = 20;
	/** How big a young one is beside a grown one. */
	public static final double SIZE = 0.62;
	private static final int A_TREAT_IS_WORTH = CHILDHOOD / 12;
	private static final double CONTENT = 0.6;

	/** Why somebody does not court. */
	public enum No { RESTS, NO_NOOK, NOT_CONTENT, HOUSE_FULL }

	private Family() {
	}

	/** @return what is against it, the thing that can be helped least first, or null */
	public static No objection(int rests, boolean hasNook, double mood, int household) {
		return rests > 0 ? No.RESTS : !hasNook ? No.NO_NOOK : mood < CONTENT ? No.NOT_CONTENT : household >= MOST ? No.HOUSE_FULL : null;
	}

	/** @param left what there is left of a childhood */
	public static int afterTreat(int left) {
		return Math.max(1, left - A_TREAT_IS_WORTH);
	}
}
