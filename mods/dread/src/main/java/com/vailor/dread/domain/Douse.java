package com.vailor.dread.domain;

/**
 * The mind of something that lives on light and cannot stand in it. It puts out the lights behind a
 * player, one at a time, and comes through the dark it has made. Good light always stops it.
 */
public final class Douse {
	private final DouseProfile profile;
	private DouseStage stage = DouseStage.LURKING;
	private double timeLeft;
	private int snuffed;
	private int retreats;

	public Douse(DouseProfile profile) {
		this.profile = profile;
	}

	/** Picks up where a saved one left off. Values that make no sense become ones that do. */
	public static Douse resume(DouseProfile profile, DouseStage stage, double timeLeft, int snuffed, int retreats) {
		Douse douse = new Douse(profile);
		// A flame it was drawing on has had time to recover.
		douse.stage = stage == DouseStage.DRAWING ? DouseStage.GROPING : stage;
		double longest = Math.max(profile.between(), profile.recoilFor());
		douse.timeLeft = Double.isNaN(timeLeft) ? 0 : Math.clamp(timeLeft, 0, longest);
		douse.snuffed = Math.clamp(snuffed, 0, profile.mostSnuffed());
		douse.retreats = Math.clamp(retreats, 0, profile.retreats());
		return douse;
	}

	public DouseStage stage() {
		return stage;
	}

	public double timeLeft() {
		return timeLeft;
	}

	public int snuffed() {
		return snuffed;
	}

	public int retreats() {
		return retreats;
	}

	/** How far gone the flame is that it draws on, from 0 to 1. */
	public double drawn() {
		return stage == DouseStage.DRAWING ? 1 - timeLeft / profile.drawTime() : 0;
	}

	/** Whether it may put out any more in this visit. */
	public boolean isHungry() {
		return snuffed < profile.mostSnuffed();
	}

	public boolean canTouch(boolean playerLit) {
		return stage == DouseStage.CLOSING && !playerLit;
	}

	/** One touch is enough for it. */
	public void touched() {
		recoil();
	}

	public void wounded() {
		recoil();
	}

	/** Something else put the flame out, or took it away. */
	public void lostFlame() {
		if (stage == DouseStage.DRAWING) {
			enter(DouseStage.GROPING, profile.between());
		}
	}

	public Presence presence(double distance, double reach, boolean seen) {
		return stage == DouseStage.LURKING || stage == DouseStage.LEAVING ? Presence.NONE : Presence.at(distance, reach, seen);
	}

	public DouseIntent advance(Gloom now, double seconds) {
		timeLeft = Math.max(0, timeLeft - seconds);
		if (now.repelled() || retreats >= profile.retreats() && stage == DouseStage.RECOILING && timeLeft == 0) {
			enter(DouseStage.LEAVING, 0);
		}
		if (stage == DouseStage.LEAVING) {
			return DouseIntent.LEAVE;
		}
		if (now.light() > profile.bearable() && stage != DouseStage.RECOILING) {
			recoil();
		}
		return switch (stage) {
			case LURKING, GROPING, CLOSING -> choose(now);
			case DRAWING -> whileDrawing(now);
			case RECOILING -> whileRecoiling(now);
			case LEAVING -> DouseIntent.LEAVE;
		};
	}

	private void enter(DouseStage next, double time) {
		stage = next;
		timeLeft = time;
	}

	private void recoil() {
		if (stage != DouseStage.LEAVING) {
			retreats++;
			enter(DouseStage.RECOILING, profile.recoilFor());
		}
	}

	/** Lights first. Only when none is left, and its player stands in the dark, does it come for them. */
	private DouseIntent choose(Gloom now) {
		if (!now.hasPlayer()) {
			enter(DouseStage.LURKING, timeLeft);
			return DouseIntent.LURK;
		}
		if (now.hasFlame() && isHungry()) {
			enter(DouseStage.GROPING, timeLeft);
			if (now.inReach() && timeLeft == 0) {
				enter(DouseStage.DRAWING, profile.drawTime());
				return DouseIntent.DRAW;
			}
			return now.inReach() ? DouseIntent.LURK : DouseIntent.GROPE;
		}
		if (now.playerLit()) {
			enter(DouseStage.LURKING, timeLeft);
			return DouseIntent.LURK;
		}
		enter(DouseStage.CLOSING, timeLeft);
		return DouseIntent.CLOSE_IN;
	}

	private DouseIntent whileDrawing(Gloom now) {
		if (!now.hasPlayer() || !now.hasFlame() || !now.inReach()) {
			enter(DouseStage.GROPING, profile.between());
			return DouseIntent.LURK;
		}
		if (timeLeft > 0) {
			return DouseIntent.DRAW;
		}
		snuffed++;
		enter(DouseStage.GROPING, profile.between());
		return DouseIntent.SNUFF;
	}

	private DouseIntent whileRecoiling(Gloom now) {
		if (timeLeft > 0) {
			return DouseIntent.RECOIL;
		}
		enter(DouseStage.LURKING, 0);
		return choose(now);
	}
}
