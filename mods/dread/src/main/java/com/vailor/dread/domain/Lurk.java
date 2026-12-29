package com.vailor.dread.domain;

import java.util.Optional;

/**
 * The mind of something blind. It gathers certainty from noises, loses it in the quiet, and goes to
 * where the last noise was. Whoever made the noise may be long gone: it has no way to know.
 *
 * <p>It takes one step at a time, so a blow always comes after a rise, and a rise after an approach.
 */
public final class Lurk {
	/** Water soaks back in faster than it dries out. */
	private static final double SOAKS_PER_SECOND = 2;

	private final LurkProfile profile;
	private LurkStage stage = LurkStage.SETTLED;
	private double timeLeft;
	private double certainty;
	private double wetness;
	private Optional<Spot> target = Optional.empty();

	public Lurk(LurkProfile profile) {
		this.profile = profile;
		this.wetness = profile.driesIn();
	}

	/** Picks up where a saved one left off. Values that make no sense become ones that do. */
	public static Lurk resume(LurkProfile profile, LurkStage stage, double timeLeft, double certainty, double wetness,
			Optional<Spot> target) {
		Lurk lurk = new Lurk(profile);
		boolean needsTarget = stage == LurkStage.CLOSING || stage == LurkStage.RISING;
		lurk.stage = needsTarget && target.isEmpty() ? LurkStage.SETTLED : stage;
		lurk.timeLeft = clampOr(timeLeft, profile.timeIn(lurk.stage), profile.timeIn(lurk.stage));
		lurk.certainty = clampOr(certainty, LurkProfile.CERTAIN, 0);
		lurk.wetness = clampOr(wetness, profile.driesIn(), profile.driesIn());
		lurk.target = target;
		return lurk;
	}

	private static double clampOr(double value, double most, double otherwise) {
		return Double.isNaN(value) ? otherwise : Math.clamp(value, 0, most);
	}

	public LurkStage stage() {
		return stage;
	}

	public double timeLeft() {
		return timeLeft;
	}

	public double certainty() {
		return certainty;
	}

	public double wetness() {
		return wetness;
	}

	/** The last noise it could make out. */
	public Optional<Spot> target() {
		return target;
	}

	/** How much of the current rise or recovery is over, from 0 to 1. */
	public double progress() {
		double whole = profile.timeIn(stage);
		return whole == 0 ? 0 : 1 - timeLeft / whole;
	}

	/** It frightens nobody while it passes for mud. */
	public Presence presence(double distance, double reach, boolean seen) {
		return stage == LurkStage.SETTLED ? Presence.NONE : Presence.at(distance, reach, seen);
	}

	/** Throwing its weight about, or getting away, it hears nothing: so a rise cannot be steered. */
	private boolean isDeaf() {
		return stage == LurkStage.RISING || stage == LurkStage.SPENT || stage == LurkStage.RETREATING;
	}

	public void hear(Noise noise, Spot here) {
		double clarity = noise.clarityAt(here);
		if (clarity > 0 && !isDeaf()) {
			certainty = Math.min(LurkProfile.CERTAIN, certainty + profile.clearNoise() * clarity);
			target = Optional.of(noise.where());
		}
	}

	/** Something touched it. That needs no listening. */
	public void feel(Spot where) {
		if (!isDeaf()) {
			certainty = LurkProfile.CERTAIN;
			target = Optional.of(where);
		}
	}

	public LurkIntent advance(Surroundings now, double seconds) {
		timeLeft = Math.max(0, timeLeft - seconds);
		wetness = Math.clamp(wetness + (now.wet() ? SOAKS_PER_SECOND : -1) * seconds, 0, profile.driesIn());
		if (!isDeaf()) {
			certainty = Math.max(0, certainty - profile.fade() * seconds);
		}
		boolean parched = wetness == 0 && stage != LurkStage.RISING && stage != LurkStage.SPENT;
		if (stage != LurkStage.RETREATING && (now.driven() || parched)) {
			enter(LurkStage.RETREATING);
			return LurkIntent.GO_UNDER;
		}
		return switch (stage) {
			case SETTLED -> whileSettled();
			case LISTENING -> whileListening(now);
			case CLOSING -> whileClosing(now);
			case RISING -> whileRising();
			case SPENT -> whileSpent();
			case RETREATING -> whileRetreating(now);
		};
	}

	private void enter(LurkStage next) {
		stage = next;
		timeLeft = profile.timeIn(next);
	}

	private LurkIntent whileSettled() {
		if (certainty < profile.stirAt()) {
			return LurkIntent.LIE_STILL;
		}
		enter(LurkStage.LISTENING);
		return LurkIntent.LISTEN;
	}

	private LurkIntent whileListening(Surroundings now) {
		if (certainty == 0) {
			settle();
			return LurkIntent.LIE_STILL;
		}
		if (certainty >= profile.closeAt()) {
			enter(LurkStage.CLOSING);
			return LurkIntent.CLOSE_IN;
		}
		return now.watched() || isWithinReach(now) ? LurkIntent.LISTEN : LurkIntent.CREEP;
	}

	private LurkIntent whileClosing(Surroundings now) {
		if (certainty < profile.stirAt()) {
			enter(LurkStage.LISTENING);
			return LurkIntent.LISTEN;
		}
		if (!isWithinReach(now)) {
			return LurkIntent.CLOSE_IN;
		}
		if (!now.headroom()) {
			return LurkIntent.LISTEN;
		}
		enter(LurkStage.RISING);
		return LurkIntent.REAR_UP;
	}

	private boolean isWithinReach(Surroundings now) {
		return target.filter(spot -> now.here().levelDistanceTo(spot) <= profile.strikeRange()).isPresent();
	}

	private LurkIntent whileRising() {
		if (timeLeft > 0) {
			return LurkIntent.REAR_UP;
		}
		enter(LurkStage.SPENT);
		certainty = Math.min(certainty, profile.afterSlam());
		return LurkIntent.SLAM;
	}

	private LurkIntent whileSpent() {
		if (timeLeft > 0) {
			return LurkIntent.GATHER;
		}
		enter(LurkStage.LISTENING);
		return LurkIntent.LISTEN;
	}

	/** The time only counts while it lies safe and soaked. */
	private LurkIntent whileRetreating(Surroundings now) {
		if (now.driven() || wetness < profile.driesIn()) {
			timeLeft = profile.hideTime();
		}
		if (timeLeft > 0) {
			return LurkIntent.GO_UNDER;
		}
		settle();
		return LurkIntent.LIE_STILL;
	}

	private void settle() {
		enter(LurkStage.SETTLED);
		certainty = 0;
		target = Optional.empty();
	}
}
