package com.vailor.dread.domain;

/**
 * The mind of a line of walkers that wants nothing but to pass. Whoever lets it is safe, and is thanked for it.
 * Whoever does not is followed, slowly, until day, water or protected ground.
 */
public final class Procession {
	/** What being reached costs. */
	public enum Toll {
		NONE, WARMTH, HARM
	}

	private final ProcessionProfile profile;
	private ProcessionStage stage = ProcessionStage.PASSING;
	private double timeLeft;
	private double inTheWayFor;
	private double untilNextToll;
	private int tolls;
	private boolean disturbed;

	public Procession(ProcessionProfile profile) {
		this.profile = profile;
		timeLeft = profile.roadTime();
	}

	/** Picks up where a saved one left off. Values that make no sense become ones that do. */
	public static Procession resume(ProcessionProfile profile, ProcessionStage stage, double timeLeft, int tolls, boolean disturbed) {
		Procession procession = new Procession(profile);
		procession.stage = stage;
		procession.timeLeft = Double.isNaN(timeLeft) ? 0 : Math.clamp(timeLeft, 0, stage == ProcessionStage.TURNING ? profile.turnTime() : profile.roadTime());
		procession.tolls = Math.max(0, tolls);
		procession.disturbed = disturbed || stage == ProcessionStage.TURNING || stage == ProcessionStage.FOLLOWING;
		return procession;
	}

	public ProcessionStage stage() {
		return stage;
	}

	public double timeLeft() {
		return timeLeft;
	}

	public int tolls() {
		return tolls;
	}

	public boolean isDisturbed() {
		return disturbed;
	}

	/** Whether it has somebody already. The first to offend it is the one it follows. */
	public boolean isAfterSomebody() {
		return stage == ProcessionStage.TURNING || stage == ProcessionStage.FOLLOWING;
	}

	/** A light is left for whoever let it pass to the very end. */
	public boolean leavesThanks() {
		return stage == ProcessionStage.FADING && !disturbed;
	}

	/** Somebody crossed the line, struck a bearer or threw light on one. @return whether they are the one it is after now */
	public boolean offended() {
		if (stage != ProcessionStage.PASSING) {
			return false;
		}
		disturbed = true;
		enter(ProcessionStage.TURNING, profile.turnTime());
		return true;
	}

	/** Somebody stands in its way, or nobody does. Stepping aside in time is enough. @return whether that offended it */
	public boolean blocked(boolean inTheWay, double seconds) {
		inTheWayFor = inTheWay && stage == ProcessionStage.PASSING ? inTheWayFor + seconds : 0;
		return inTheWayFor >= profile.patience() && offended();
	}

	/** It has reached the one it follows. */
	public Toll reached() {
		if (stage != ProcessionStage.FOLLOWING || untilNextToll > 0) {
			return Toll.NONE;
		}
		untilNextToll = profile.betweenTolls();
		tolls++;
		return tolls <= profile.gentleTolls() ? Toll.WARMTH : Toll.HARM;
	}

	/** How it is felt: a chill from the side of the road, and more than that from the front of it. */
	public Presence presence(double distance, double reach, boolean seen, boolean isTheOffender) {
		return switch (stage) {
			case FADING -> Presence.NONE;
			case PASSING -> Presence.at(distance, reach, false);
			case TURNING, FOLLOWING -> Presence.at(distance, reach, seen && isTheOffender);
		};
	}

	public ProcessionStage advance(Passage now, double seconds) {
		untilNextToll = Math.max(0, untilNextToll - seconds);
		if (stage != ProcessionStage.FOLLOWING) {
			timeLeft = Math.max(0, timeLeft - seconds);
		}
		boolean over = now.isDay() || switch (stage) {
			case PASSING -> now.roadEnds() || timeLeft == 0;
			case TURNING, FOLLOWING -> !now.hasOffender() || now.offenderSafe();
			case FADING -> true;
		};
		if (over) {
			enter(ProcessionStage.FADING, 0);
		} else if (stage == ProcessionStage.TURNING && timeLeft == 0) {
			enter(ProcessionStage.FOLLOWING, 0);
		}
		return stage;
	}

	private void enter(ProcessionStage next, double time) {
		stage = next;
		timeLeft = time;
	}
}
