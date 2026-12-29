package com.vailor.encore.domain.barnacle;

/** One lash of a barnacle's tongue, from the first gape to the rest after it. */
public final class TongueLash {
	public enum Stage { RESTS, GAPES, SHOOTS, HOLDS, REELS }

	/** What happens in this very tick. */
	public enum Beat { NOTHING, GAPE, AIM, SHOOT, LET_GO }

	/** The fair warning. */
	public static final int TICKS_TO_GAPE = 30;
	/** Where the tongue goes is settled this long before it goes, so moving aside works from close by too. */
	public static final int AIMS_BEFORE = 10;
	/** Blocks a tick. */
	public static final double SPEED = 1.1;
	public static final double REACH = 14;
	/** Of being held, then it tires. Air lasts three times as long. */
	public static final int HOLDS_FOR = 100;
	static final int TICKS_TO_REEL = 12;
	static final int TICKS_TO_REST = 100;

	private Stage stage = Stage.RESTS;
	private int ticks = TICKS_TO_REST;

	public Beat tick(boolean sees) {
		ticks++;
		switch (stage) {
			case RESTS -> {
				if (sees && ticks >= TICKS_TO_REST) {
					enter(Stage.GAPES);
					return Beat.GAPE;
				}
			}
			case GAPES -> {
				if (ticks == TICKS_TO_GAPE - AIMS_BEFORE) {
					return Beat.AIM;
				}
				if (ticks >= TICKS_TO_GAPE) {
					enter(Stage.SHOOTS);
					return Beat.SHOOT;
				}
			}
			case SHOOTS -> {
				if (ticks * SPEED >= REACH) {
					letGo();
				}
			}
			case HOLDS -> {
				if (ticks >= HOLDS_FOR) {
					letGo();
					return Beat.LET_GO;
				}
			}
			case REELS -> {
				if (ticks >= TICKS_TO_REEL) {
					enter(Stage.RESTS);
				}
			}
		}
		return Beat.NOTHING;
	}

	private void enter(Stage next) {
		stage = next;
		ticks = 0;
	}

	public void caught() {
		if (stage == Stage.SHOOTS) {
			enter(Stage.HOLDS);
		}
	}

	/** Missed, cut, blocked or bitten: the tongue goes back in. */
	public void letGo() {
		if (stage == Stage.SHOOTS || stage == Stage.HOLDS || stage == Stage.GAPES) {
			enter(Stage.REELS);
		}
	}

	public Stage stage() {
		return stage;
	}

	/** 1 out as far as it went, 0 back in the mouth. */
	public double reeled() {
		return stage == Stage.REELS ? 1 - (double) ticks / TICKS_TO_REEL : 1;
	}
}
