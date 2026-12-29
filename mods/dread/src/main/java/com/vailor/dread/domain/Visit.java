package com.vailor.dread.domain;

/**
 * The mind of something that wants to be let in. It comes to a door, knocks a fixed number of times and
 * leaves. Only a person can turn that into anything worse, by opening to it or going out to it.
 */
public final class Visit {
	private final VisitProfile profile;
	private VisitStage stage = VisitStage.COMING;
	private double timeLeft;
	private int knocked;
	private double seenFor;
	private double heldUpFor;
	private double litFor;
	private double cutOffFor;
	private int blows;

	public Visit(VisitProfile profile) {
		this.profile = profile;
		this.timeLeft = profile.comesFor();
	}

	/** Picks up where a saved one left off. Values that make no sense become ones that do. */
	public static Visit resume(VisitProfile profile, VisitStage stage, double timeLeft, int knocked, int blows) {
		Visit visit = new Visit(profile);
		visit.stage = stage;
		double longest = stage == VisitStage.WAITING ? profile.pause() : profile.timeIn(stage);
		visit.timeLeft = Double.isNaN(timeLeft) ? profile.timeIn(stage) : Math.clamp(timeLeft, 0, longest);
		visit.knocked = Math.clamp(knocked, 0, profile.allKnocks());
		visit.blows = Math.clamp(blows, 0, profile.blows());
		return visit;
	}

	public VisitStage stage() {
		return stage;
	}

	public double timeLeft() {
		return timeLeft;
	}

	public int knocked() {
		return knocked;
	}

	public int blows() {
		return blows;
	}

	/** Behind a door it is felt and never seen. */
	public Presence presence(double distance, double reach, boolean seen) {
		return stage == VisitStage.LEAVING ? Presence.NONE : Presence.at(distance, reach, seen && stage == VisitStage.LET_IN);
	}

	public boolean canStrike() {
		return stage == VisitStage.LET_IN && !isLooming();
	}

	private boolean isLooming() {
		return timeLeft > profile.staysFor() - profile.looms();
	}

	/** Outside, one is enough. Inside it is bolder than that. */
	public void wounded() {
		blows++;
		if (stage != VisitStage.LET_IN || blows >= profile.blows()) {
			leave();
		}
	}

	public VisitIntent advance(Doorstep now, double seconds) {
		timeLeft = Math.max(0, timeLeft - seconds);
		if (now.repelled()) {
			leave();
		}
		return switch (stage) {
			case COMING -> whileComing(now);
			case WAITING -> whileWaiting(now, seconds);
			case LET_IN -> whileLetIn(now, seconds);
			case LEAVING -> whileLeaving(now);
		};
	}

	private void enter(VisitStage next) {
		stage = next;
		timeLeft = profile.timeIn(next);
	}

	private VisitIntent leave() {
		if (stage != VisitStage.LEAVING) {
			enter(VisitStage.LEAVING);
		}
		return VisitIntent.GO;
	}

	private VisitIntent whileComing(Doorstep now) {
		if (!now.welcome() || now.met() || timeLeft == 0) {
			return leave();
		}
		if (!now.arrived()) {
			return VisitIntent.COME;
		}
		enter(VisitStage.WAITING);
		return VisitIntent.STAND;
	}

	private VisitIntent whileWaiting(Doorstep now, double seconds) {
		if (now.opened() || now.met()) {
			// Whoever has heard no knock cannot have answered one.
			if (knocked == 0) {
				return leave();
			}
			enter(VisitStage.LET_IN);
			return VisitIntent.LOOM;
		}
		if (!now.welcome()) {
			return leave();
		}
		seenFor = now.seen() ? seenFor + seconds : 0;
		if (seenFor >= profile.shyFor()) {
			return leave();
		}
		if (now.seen()) {
			return VisitIntent.STEP_ASIDE;
		}
		if (timeLeft > 0) {
			return VisitIntent.STAND;
		}
		if (!now.shut() || !now.arrived()) {
			heldUpFor += seconds;
			return heldUpFor >= profile.pause() ? leave() : VisitIntent.STAND;
		}
		heldUpFor = 0;
		if (knocked >= profile.allKnocks()) {
			return leave();
		}
		knocked++;
		timeLeft = knocked % profile.knocks() == 0 ? profile.pause() : profile.betweenKnocks();
		return VisitIntent.KNOCK;
	}

	private VisitIntent whileLetIn(Doorstep now, double seconds) {
		litFor = now.light() >= profile.strongLight() ? litFor + seconds : Math.max(0, litFor - seconds);
		cutOffFor = now.cutOff() ? cutOffFor + seconds : 0;
		if (!now.hasPrey() || timeLeft == 0 || litFor >= profile.bearsLight() || cutOffFor >= profile.shutOutAfter()) {
			return leave();
		}
		return isLooming() ? VisitIntent.LOOM : VisitIntent.ENTER;
	}

	private VisitIntent whileLeaving(Doorstep now) {
		return now.seen() && timeLeft > 0 ? VisitIntent.GO : VisitIntent.VANISH;
	}
}
