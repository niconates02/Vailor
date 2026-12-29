package com.vailor.kingdom.domain.work;

/** What practice does for someone's work, from 0 for a beginner to 1 for a master. */
public final class Mastery {
	private static final double FASTER = 0.6;
	private static final double SPIRITED = 0.15;
	private static final double SPARES = 0.25;
	private static final double EXTRA = 0.2;
	private static final double FINER = 0.15;

	private Mastery() {
	}

	/** How long something takes them that takes a beginner this long. */
	public static int ticks(int beginner, double skill) {
		return Math.max(1, (int) Math.round(beginner * (1 - FASTER * skill)));
	}

	/** Good spirits make light work, and low ones heavy. {@code spirits} is from -1 to 1. */
	public static int ticks(int beginner, double skill, double spirits) {
		return Math.max(1, (int) Math.round(ticks(beginner, skill) * (1 - SPIRITED * spirits)));
	}

	/** Whether they get by with one ingredient less this time. {@code roll} is from 0 to 1. */
	public static boolean sparesOne(double skill, double roll) {
		return roll < SPARES * skill;
	}

	/** Whether there turns out to be one more than usual. */
	public static boolean makesOneMore(double skill, double roll) {
		return roll < EXTRA * skill;
	}

	/** Whether a tool turns out better than an ordinary one. */
	public static boolean makesItFine(double skill, double roll) {
		return roll < FINER * skill;
	}
}
