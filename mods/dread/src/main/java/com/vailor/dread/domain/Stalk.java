package com.vailor.dread.domain;

/** One stalker's pursuit of one player at a time. Holds all of its decisions and no game objects. */
public final class Stalk {
	private final StalkProfile profile;
	private StalkPhase phase;
	private double restLeft;
	private double staredAtFor;

	public Stalk(StalkProfile profile) {
		this(profile, StalkPhase.DISTANT, 0);
	}

	private Stalk(StalkProfile profile, StalkPhase phase, double restLeft) {
		this.profile = profile;
		this.phase = phase;
		this.restLeft = Double.isNaN(restLeft) ? 0 : Math.clamp(restLeft, 0, profile.rest());
	}

	public static Stalk resume(StalkProfile profile, StalkPhase phase, double restLeft) {
		return new Stalk(profile, phase, restLeft);
	}

	public StalkPhase phase() {
		return phase;
	}

	public double restLeft() {
		return restLeft;
	}

	/** Takes in the moment, moves at most one phase, and says what to do next. */
	public StalkIntent advance(Observation seen, double seconds) {
		if (seen.repelled()) {
			withdraw();
			return StalkIntent.WITHDRAW;
		}
		restLeft = Math.max(0, restLeft - seconds);
		staredAtFor = seen.lookedAt() ? staredAtFor + seconds : 0;
		if (staredAtFor >= profile.nerve()) {
			withdraw();
		}
		if (restLeft == 0) {
			phase = nextPhase(seen);
			if (seen.sheltered() && phase != StalkPhase.DISTANT) {
				phase = StalkPhase.WATCHING;
			}
		}
		return intent(seen);
	}

	/** It was hurt. Only a stalker already committed to the hunt stands its ground. */
	public void wounded() {
		if (phase != StalkPhase.HUNTING) {
			withdraw();
		}
	}

	/** It landed a blow. One is enough: it slips away and the watching starts again. */
	public void struck() {
		withdraw();
	}

	/** Its player is gone. */
	public void lostQuarry() {
		phase = StalkPhase.DISTANT;
		staredAtFor = 0;
	}

	private void withdraw() {
		phase = StalkPhase.DISTANT;
		restLeft = profile.rest();
		staredAtFor = 0;
	}

	private StalkPhase nextPhase(Observation seen) {
		if (seen.distance() > profile.loseRange()) {
			return StalkPhase.DISTANT;
		}
		Dread dread = seen.dread();
		return switch (phase) {
			case DISTANT -> seen.distance() <= profile.watchRange() ? StalkPhase.WATCHING : StalkPhase.DISTANT;
			case WATCHING -> dread.isAtLeast(profile.closeAt()) ? StalkPhase.CLOSING : StalkPhase.WATCHING;
			case CLOSING -> {
				if (!dread.isAtLeast(profile.loseInterestBelow())) {
					yield StalkPhase.WATCHING;
				}
				boolean ready = dread.isAtLeast(profile.huntAt()) && seen.distance() <= profile.huntRange();
				yield ready ? StalkPhase.HUNTING : StalkPhase.CLOSING;
			}
			case HUNTING -> dread.isAtLeast(profile.closeAt()) ? StalkPhase.HUNTING : StalkPhase.WATCHING;
		};
	}

	private StalkIntent intent(Observation seen) {
		if (restLeft > 0 && seen.distance() < profile.loseRange()) {
			return StalkIntent.WITHDRAW;
		}
		if (seen.lookedAt()) {
			return StalkIntent.FREEZE;
		}
		if (restLeft > 0) {
			return StalkIntent.WATCH;
		}
		return switch (phase) {
			case DISTANT -> StalkIntent.APPROACH;
			case WATCHING -> seen.distance() < profile.keepAway() ? StalkIntent.WITHDRAW : StalkIntent.WATCH;
			case CLOSING -> seen.distance() > profile.closeRange() ? StalkIntent.APPROACH : StalkIntent.WATCH;
			case HUNTING -> StalkIntent.ATTACK;
		};
	}
}
