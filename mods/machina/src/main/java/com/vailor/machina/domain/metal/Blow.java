package com.vailor.machina.domain.metal;

/** Air blown through pig iron in a converter burns its carbon away: first it is steel, and soon after soft iron. */
public final class Blow {
	/** Ticks of air from bellows at 32 turns a minute. */
	public static final double TO_STEEL = 400;
	public static final double TO_SOFT_IRON = 560;
	/** What a comparator reads. Only steel and more carries ten blocks of redstone dust. */
	public static final int SIGNAL_OF_STEEL = 10;
	public static final int SIGNAL_OF_SOFT_IRON = 15;
	private static final int STEPS_OF_PIG_IRON = 6;
	private static final double TICKS_TO_TILT = 20;
	/** The part of its way over at which it begins to pour. */
	public static final double POURS_AT = 0.6;
	private static final double UPRIGHT = 0.1;

	/** What is in it, by how long it was blown. */
	public enum Stage {
		PIG_IRON("pig_iron"),
		STEEL("steel"),
		SOFT_IRON("iron");

		private final String metal;

		Stage(String metal) {
			this.metal = metal;
		}

		public String metal() {
			return metal;
		}
	}

	private Blow() {
	}

	public static Stage stage(double blown) {
		return blown < TO_STEEL ? Stage.PIG_IRON : blown < TO_SOFT_IRON ? Stage.STEEL : Stage.SOFT_IRON;
	}

	/** How far the whole charge is after more pig iron was added to it. */
	public static double mixed(double blown, int before, int after) {
		return after <= 0 ? 0 : blown * before / after;
	}

	/** @return 1 to 6 for pig iron, then 10, then 15 */
	public static int signal(double blown) {
		return switch (stage(blown)) {
			case PIG_IRON -> 1 + (int) (STEPS_OF_PIG_IRON * Math.max(0, blown) / TO_STEEL);
			case STEEL -> SIGNAL_OF_STEEL;
			case SOFT_IRON -> SIGNAL_OF_SOFT_IRON;
		};
	}

	/**
	 * Where the vessel is one tick later. A turning shaft tips it over, whichever way it turns, and it swings back when let go.
	 *
	 * @param tilt 0 upright, 1 all the way over
	 * @param speed turns a minute
	 */
	public static double tilt(double tilt, double speed) {
		double step = speed == 0 ? -1 : Math.min(2, Math.abs(speed) / 32);
		return Math.clamp(tilt + step / TICKS_TO_TILT, 0, 1);
	}

	/** Only upright does it meet the bellows and take a charge. */
	public static boolean upright(double tilt) {
		return tilt < UPRIGHT;
	}
}
