package com.vailor.dread.domain;

/**
 * One creature's life behind a borrowed shape: worn, shed, hunting, slipping away, worn again.
 * Holds all of its decisions and no game objects. Which shape it wears is not its concern.
 */
public final class Disguise {
	private final DisguiseProfile profile;
	private DisguiseStage stage;
	/** Seconds until the stage's own event: the next visit, the end of shedding, or the end of its rest. */
	private double timeLeft;
	private int blowsLanded;
	private boolean staring;
	private boolean readyToChange;

	public Disguise(DisguiseProfile profile) {
		this(profile, DisguiseStage.WORN, profile.visitEvery(), 0);
	}

	private Disguise(DisguiseProfile profile, DisguiseStage stage, double timeLeft, int blowsLanded) {
		this.profile = profile;
		this.stage = stage;
		double longest = profile.longest(stage);
		this.timeLeft = Double.isNaN(timeLeft) ? longest : Math.clamp(timeLeft, 0, longest);
		this.blowsLanded = Math.clamp(blowsLanded, 0, profile.blows() - 1);
	}

	/** Picks up a saved life. A time that makes no sense is replaced by the longest the stage allows. */
	public static Disguise resume(DisguiseProfile profile, DisguiseStage stage, double timeLeft, int blowsLanded) {
		return new Disguise(profile, stage, timeLeft, blowsLanded);
	}

	public DisguiseStage stage() {
		return stage;
	}

	public double timeLeft() {
		return timeLeft;
	}

	public int blowsLanded() {
		return blowsLanded;
	}

	public boolean isWorn() {
		return stage == DisguiseStage.WORN;
	}

	/** How much of the shape is gone: 0 while worn, 1 in the true form. */
	public double shedProgress() {
		return switch (stage) {
			case WORN -> 0;
			case SHEDDING -> 1 - timeLeft / profile.shedTime();
			case HUNTING, SLIPPING_AWAY -> 1;
		};
	}

	/** The tell: worn and unwatched, it faces the player whatever else it is doing. */
	public boolean isStaring() {
		return staring;
	}

	public boolean canStrike() {
		return stage == DisguiseStage.HUNTING;
	}

	/** What a player feels of it. While worn that is nothing at all, however near they stand. */
	public Presence presence(double distance, double reach, boolean seen) {
		return isWorn() ? Presence.NONE : Presence.at(distance, reach, seen);
	}

	/** Takes in the moment, moves at most one stage, and says what to do next. */
	public DisguiseIntent advance(Encounter now, double seconds) {
		if (seconds < 0) {
			throw new IllegalArgumentException("time runs forward: " + seconds);
		}
		timeLeft = Math.max(0, timeLeft - seconds);
		readyToChange = false;
		DisguiseIntent intent = switch (stage) {
			case WORN -> whileWorn(now);
			case SHEDDING -> whileShedding(now);
			case HUNTING -> whileHunting(now);
			case SLIPPING_AWAY -> whileSlippingAway(now);
		};
		staring = isWorn() && now.hasPlayer() && !now.watched();
		return intent;
	}

	/** A player hurt it. No shape survives that, by day or night, on any ground. */
	public void hurtByPlayer() {
		if (isWorn()) {
			enter(DisguiseStage.SHEDDING);
			staring = false;
		}
	}

	/** It landed a blow. */
	public void struck() {
		if (!canStrike()) {
			throw new IllegalStateException("cannot strike while " + stage);
		}
		if (++blowsLanded >= profile.blows()) {
			enter(DisguiseStage.SLIPPING_AWAY);
		}
	}

	/** It has put on another shape, which it may only do when the last intent was to change. */
	public void changedShape() {
		if (!readyToChange) {
			throw new IllegalStateException("cannot change shape while " + stage + " or within sight");
		}
		readyToChange = false;
		enter(DisguiseStage.WORN);
	}

	private void enter(DisguiseStage next) {
		stage = next;
		timeLeft = profile.longest(next);
		blowsLanded = 0;
	}

	private DisguiseIntent whileWorn(Encounter now) {
		if (now.repelled()) {
			return DisguiseIntent.LEAVE;
		}
		if (dares(now)) {
			enter(DisguiseStage.SHEDDING);
			return DisguiseIntent.SHED;
		}
		if (now.distance() <= profile.visitRange() && timeLeft == 0) {
			timeLeft = profile.visitEvery();
		}
		if (now.watched() || !now.hasPlayer()) {
			return DisguiseIntent.ACT_NATURAL;
		}
		boolean visiting = timeLeft == 0 && !now.sheltered();
		return visiting ? DisguiseIntent.DRIFT : DisguiseIntent.STARE;
	}

	/** Whether it would drop the shape without being hurt. */
	private boolean dares(Encounter now) {
		return !now.daylight() && !now.sheltered() && !now.watched()
				&& now.distance() <= profile.shedRange() && now.dread().isAtLeast(profile.shedAt());
	}

	private DisguiseIntent whileShedding(Encounter now) {
		if (timeLeft > 0) {
			return DisguiseIntent.SHED;
		}
		enter(DisguiseStage.HUNTING);
		return whileHunting(now);
	}

	private DisguiseIntent whileHunting(Encounter now) {
		if (now.daylight() || now.repelled() || now.sheltered() || now.distance() > profile.loseRange()) {
			enter(DisguiseStage.SLIPPING_AWAY);
			return DisguiseIntent.FLEE;
		}
		return DisguiseIntent.ATTACK;
	}

	private DisguiseIntent whileSlippingAway(Encounter now) {
		if (now.watched() || now.repelled() || now.distance() < profile.hideRange()) {
			return DisguiseIntent.FLEE;
		}
		readyToChange = timeLeft == 0;
		return readyToChange ? DisguiseIntent.CHANGE_SHAPE : DisguiseIntent.HIDE;
	}
}
