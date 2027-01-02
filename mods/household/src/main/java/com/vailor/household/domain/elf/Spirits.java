package com.vailor.household.domain.elf;

/**
 * How an elf is, from 0 to 1 each.
 *
 * @param food how well fed it is
 * @param rest how well rested
 * @param home how good its nook is
 */
public record Spirits(double food, double rest, double home) {
	/** What troubles it most. */
	public enum Trouble { NONE, HUNGRY, TIRED, NO_HOME, RAIN, DARK, CRAMPED }

	public static final Spirits NEW_HERE = new Spirits(0.7, 0.8, 0.5);
	/** Two and a half days without a meal, and it is as hungry as it gets. */
	public static final int TICKS_TO_HUNGER = 60_000;
	/** Three days without a nap, and it is as tired as it gets. */
	public static final int TICKS_TO_TIREDNESS = 72_000;
	public static final int A_NAP = 2_400;
	private static final double EATS_BELOW = 0.65;
	private static final double FEELS_BELOW = 0.25;
	private static final double WORTH_PER_POINT = 0.1;
	private static final double CAUGHT = 0.3;
	private static final double SLOWEST = 0.55;
	private static final double FASTEST = 1.2;

	public Spirits {
		food = Math.clamp(food, 0, 1);
		rest = Math.clamp(rest, 0, 1);
		home = Math.clamp(home, 0, 1);
	}

	/** Sullen, but nobody it was before is hurt by it: a few meals and naps, and a good nook, put it right. */
	public Spirits caught() {
		return new Spirits(Math.min(food, CAUGHT), Math.min(rest, CAUGHT), 0);
	}

	public Spirits after(int ticks, boolean asleep) {
		return new Spirits(food - (double) ticks / TICKS_TO_HUNGER, asleep ? rest + (double) ticks / A_NAP : rest - (double) ticks / TICKS_TO_TIREDNESS, home);
	}

	/** @param nutrition as the game counts it: a loaf of bread is 5 */
	public Spirits fed(int nutrition) {
		return new Spirits(food + nutrition * WORTH_PER_POINT, rest, home);
	}

	public Spirits livingIn(Comfort comfort) {
		return new Spirits(food, rest, comfort.worth());
	}

	public boolean wantsToEat() {
		return food < EATS_BELOW;
	}

	/** Food matters most. */
	public double mood() {
		return 0.5 * food + 0.25 * rest + 0.25 * home;
	}

	/** How fast it works and walks. It never stops, but no bed is so good that it works well on an empty stomach. */
	public double pace() {
		return SLOWEST + (FASTEST - SLOWEST) * Math.min(1, mood() / 0.8) * Math.min(1, food / FEELS_BELOW);
	}

	/** What to say when asked why it is so slow. */
	public Trouble trouble(boolean hasNook, Comfort comfort) {
		if (food < FEELS_BELOW) {
			return Trouble.HUNGRY;
		}
		if (!hasNook) {
			return Trouble.NO_HOME;
		}
		if (rest < FEELS_BELOW) {
			return Trouble.TIRED;
		}
		return !comfort.roofed() ? Trouble.RAIN : !comfort.roomInFront() ? Trouble.CRAMPED : !comfort.lit() ? Trouble.DARK : Trouble.NONE;
	}
}
