package com.vailor.machina.domain.metal;

/** How hot a crucible is, in degrees. It takes time to warm and longer to cool. */
public final class Heat {
	public static final int COLD = 20;
	/** What air blown into a fire adds for each measure of draught, of which a fire takes at most two. */
	public static final int DRAUGHT = 400;
	/** No fire with bellows gets here: kept for furnaces to come. The tables may ask for no more than this. */
	public static final int MOST = 3000;
	private static final int WARMS = 8;
	private static final int COOLS = 2;

	/** What a crucible can sit over, and how hot it gets without help. */
	public enum Fire {
		MAGMA(700, false),
		LAVA(1100, false),
		FLAME(1100, true),
		SOUL_FLAME(1200, true);

		private final int degrees;
		private final boolean breathes;

		Fire(int degrees, boolean breathes) {
			this.degrees = degrees;
			this.breathes = breathes;
		}

		/** @param draught from 0 to 2 */
		public int reaches(double draught) {
			return degrees + (breathes ? (int) Math.round(DRAUGHT * Math.clamp(draught, 0, 2)) : 0);
		}

		/** Whether bellows help it. */
		public boolean breathes() {
			return breathes;
		}
	}

	private int degrees = COLD;

	public int degrees() {
		return degrees;
	}

	public void set(int degrees) {
		this.degrees = Math.clamp(degrees, COLD, MOST);
	}

	/** One tick over a fire that would bring it to this. */
	public void towards(int target) {
		set(degrees < target ? Math.min(target, degrees + WARMS) : Math.max(target, degrees - COOLS));
	}
}
