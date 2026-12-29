package com.vailor.household.domain.band;

/** What a wild elf thinks of somebody who comes near. */
public final class Nerve {
	public enum Feeling { CALM, WATCHES, WALKS_OFF, STEPS_AWAY }

	private static final double WATCHES_WITHIN = 10;
	private static final double WALKS_OFF_WITHIN = 20;
	private static final double RUSHED_WITHIN = 8;
	private static final double RUSHED_BY_RUNNERS_WITHIN = 14;
	private static final double WAKES_WITHIN = 5;
	private static final double WAKES_FOR_RUNNERS_WITHIN = 12;

	/** Who is alone has nobody to warn it, and is shyer. */
	private static final double NEARER_TO_ONE_ALONE = 0.7;

	private Nerve() {
	}

	/** How far off somebody seems to be. */
	public static double seems(double distance, boolean alone) {
		return alone ? distance * NEARER_TO_ONE_ALONE : distance;
	}

	/**
	 * @param creeping whether they come crouching
	 * @param trusts   whether they have been given something to eat
	 */
	public static Feeling about(double distance, boolean creeping, boolean running, boolean trusts) {
		if (creeping || trusts && !running) {
			return distance < WATCHES_WITHIN ? Feeling.WATCHES : Feeling.CALM;
		}
		if (distance < (running ? RUSHED_BY_RUNNERS_WITHIN : RUSHED_WITHIN)) {
			return Feeling.STEPS_AWAY;
		}
		return distance < WALKS_OFF_WITHIN ? Feeling.WALKS_OFF : Feeling.CALM;
	}

	/** Whether somebody wakes it. */
	public static boolean isWokenBy(double distance, boolean creeping, boolean running) {
		return !creeping && distance < (running ? WAKES_FOR_RUNNERS_WITHIN : WAKES_WITHIN);
	}
}
