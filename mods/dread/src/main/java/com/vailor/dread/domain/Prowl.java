package com.vailor.dread.domain;

/**
 * One wight's night with one player: it stalks, now and then it imitates somebody, and it hunts whoever comes to it. Holds all of its
 * decisions and no game objects. Whom it imitates is not its concern. Distances are in blocks, times in seconds.
 */
public final class Prowl {
	public static final double FARTHEST = 30;
	public static final double NEAREST = 16;
	/** No nearer than this does it show itself in a shape: closer, anybody could tell. */
	public static final double SHOWS_FROM = 20;
	/** Whoever is as near as this has walked up to it. */
	public static final double MET_WITHIN = 8;
	/** Its player has got away. */
	public static final double LOSES_BEYOND = 48;
	/** It bears being looked at for so long. */
	public static final double NERVE = 2;
	public static final int BLOWS = 3;

	/** Blocks a second that it comes nearer while nobody looks, to somebody calm, and what the greatest dread adds. */
	private static final double CREEP = 0.1;
	private static final double CREEP_WHEN_AFRAID = 0.2;
	private static final double DRIVEN_BACK = 6;
	private static final double STAYS_HIDDEN = 6;
	/** A torch on the way or a brook through the forest is not yet an end. */
	private static final double PATIENCE = 8;
	/** It turns to whoever came to it, and stands for this long. That is their start. */
	private static final double TURNS_FOR = 1.5;
	private static final double AFTER_A_BLOW = 1.5;
	private static final double HUNTS_FOR = 40;
	private static final double SEEKS_A_WAY_FOR = 5;
	/** It would rather go unseen, but nobody can stare at it for ever. */
	private static final double GONE_AFTER = 10;

	private ProwlStage stage;
	private double keeps;
	private int blows;
	private boolean known;
	private double untilShape;
	private double shapeLeft;
	private double staredAt;
	private double hidden;
	private double lost;
	private double pause;
	private double inStage;
	private double noWay;

	/** @param untilShape how long it stalks unseen before it first imitates somebody */
	public Prowl(double untilShape) {
		this(ProwlStage.STALKING, FARTHEST, 0, false, untilShape);
	}

	private Prowl(ProwlStage stage, double keeps, int blows, boolean known, double untilShape) {
		this.stage = stage;
		this.keeps = Double.isNaN(keeps) ? FARTHEST : Math.clamp(keeps, NEAREST, FARTHEST);
		this.blows = Math.clamp(blows, 0, BLOWS - 1);
		this.known = known;
		this.untilShape = Double.isNaN(untilShape) ? 0 : Math.max(0, untilShape);
	}

	public static Prowl resume(ProwlStage stage, double keeps, int blows, boolean known, double untilShape) {
		return new Prowl(stage, keeps, blows, known, untilShape);
	}

	public ProwlStage stage() {
		return stage;
	}

	/** How far from its player it wants to stand. */
	public double keeps() {
		return keeps;
	}

	public int blows() {
		return blows;
	}

	public double untilShape() {
		return untilShape;
	}

	public boolean isImitating() {
		return stage == ProwlStage.IMITATING;
	}

	/** Whether it has shown itself for what it is: a blow has fallen, on either side. Before that nobody comes to help. */
	public boolean isKnown() {
		return known;
	}

	public boolean canStrike() {
		return stage == ProwlStage.HUNTING && pause == 0;
	}

	/** What a player feels of it. In somebody's shape that is nothing at all. */
	public Presence presence(double distance, double reach, boolean seen) {
		return isImitating() ? Presence.NONE : Presence.at(distance, reach, seen);
	}

	/** Takes in the moment, moves at most one stage, and says what to do next. */
	public ProwlIntent advance(Prowling now, double seconds) {
		if (seconds < 0) {
			throw new IllegalArgumentException("time runs forward: " + seconds);
		}
		inStage += seconds;
		pause = Math.max(0, pause - seconds);
		if (stage != ProwlStage.LEAVING) {
			lost = isLost(now) ? lost + seconds : 0;
			if (now.hallowed() || lost >= PATIENCE || stage == ProwlStage.HUNTING && isOver(now, seconds)) {
				enter(ProwlStage.LEAVING);
			} else if (now.met() && stage != ProwlStage.HUNTING) {
				hunt();
			}
		}
		return switch (stage) {
			case STALKING -> whileStalking(now, seconds);
			case IMITATING -> whileImitating(now, seconds);
			case HUNTING -> pause > 0 ? ProwlIntent.HOLD : ProwlIntent.CHASE;
			case LEAVING -> !now.seen() || inStage >= GONE_AFTER ? ProwlIntent.VANISH : ProwlIntent.GO;
		};
	}

	/** It has taken on a shape, which it may only do when that was the last intent. */
	public void imitate(double seconds) {
		if (stage != ProwlStage.STALKING || untilShape > 0) {
			throw new IllegalStateException("no shape while " + stage + " with " + untilShape + " to go");
		}
		enter(ProwlStage.IMITATING);
		shapeLeft = seconds;
	}

	/** There is nobody to imitate, or it has just done so: not again for so long. */
	public void restFromShapes(double seconds) {
		untilShape = seconds;
	}

	/** Somebody it may hunt struck it. */
	public void struckBySomebody() {
		known = true;
		if (stage == ProwlStage.STALKING || stage == ProwlStage.IMITATING) {
			hunt();
		}
	}

	/** Anything else hurt it: no shape survives that. */
	public void hurt() {
		if (isImitating()) {
			enter(ProwlStage.STALKING);
		}
	}

	/** Its player is another one's, or not to be hunted. */
	public void letGo() {
		if (stage != ProwlStage.LEAVING) {
			enter(ProwlStage.LEAVING);
		}
	}

	/** It landed a blow. */
	public void struck() {
		if (!canStrike()) {
			throw new IllegalStateException("cannot strike while " + stage);
		}
		known = true;
		pause = AFTER_A_BLOW;
		if (++blows >= BLOWS) {
			enter(ProwlStage.LEAVING);
		}
	}

	private void hunt() {
		enter(ProwlStage.HUNTING);
		pause = TURNS_FOR;
	}

	private void enter(ProwlStage next) {
		stage = next;
		inStage = 0;
		staredAt = 0;
		hidden = 0;
		noWay = 0;
	}

	private boolean isLost(Prowling now) {
		return !now.hasPlayer() || now.distance() > LOSES_BEYOND || now.sheltered() || now.exposed();
	}

	/** In a hunt, good light or a house ends it at once. */
	private boolean isOver(Prowling now, double seconds) {
		noWay = now.cutOff() ? noWay + seconds : 0;
		return !now.hasPlayer() || now.sheltered() || inStage >= HUNTS_FOR || noWay >= SEEKS_A_WAY_FOR;
	}

	private ProwlIntent whileStalking(Prowling now, double seconds) {
		if (hidden > 0) {
			hidden = Math.max(0, hidden - seconds);
			return ProwlIntent.HIDE;
		}
		if (now.seen()) {
			staredAt += seconds;
			if (staredAt >= NERVE) {
				staredAt = 0;
				hidden = STAYS_HIDDEN;
				keeps = Math.min(FARTHEST, keeps + DRIVEN_BACK);
				return ProwlIntent.HIDE;
			}
			return ProwlIntent.HOLD;
		}
		staredAt = 0;
		untilShape = Math.max(0, untilShape - seconds);
		keeps = Math.max(NEAREST, keeps - seconds * (CREEP + CREEP_WHEN_AFRAID * now.dread().value() / Dread.MAX));
		return untilShape == 0 && now.hasPlayer() && now.distance() >= SHOWS_FROM && !now.sheltered() ? ProwlIntent.TAKE_SHAPE : ProwlIntent.LURK;
	}

	private ProwlIntent whileImitating(Prowling now, double seconds) {
		shapeLeft = now.believable() ? shapeLeft - seconds : Math.min(0, shapeLeft - seconds);
		if (shapeLeft > 0) {
			return ProwlIntent.SHOW;
		}
		// The shape goes where nobody sees it go. Where there is no such place, all of it does.
		if (!now.seen()) {
			enter(ProwlStage.STALKING);
			hidden = STAYS_HIDDEN;
		} else if (shapeLeft <= -GONE_AFTER) {
			enter(ProwlStage.LEAVING);
			return ProwlIntent.VANISH;
		}
		return ProwlIntent.HIDE;
	}
}
