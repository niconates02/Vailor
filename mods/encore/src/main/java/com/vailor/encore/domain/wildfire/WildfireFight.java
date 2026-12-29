package com.vailor.encore.domain.wildfire;

/**
 * What a wildfire does, and when. Every attack has a stage of its own before it in which nothing can hurt yet, and
 * a pause after it in which it can be hit.
 */
public final class WildfireFight {
	public enum Stage { STALKS, WARNS_OF_WAVE, WARNS_OF_VOLLEY, VOLLEY, STAGGERS }

	/** What happens in this very tick. */
	public enum Beat { NOTHING, WARN_OF_WAVE, WAVE, WARN_OF_VOLLEY, SHOT }

	public static final int TICKS_TO_WARN_OF_WAVE = 30;
	public static final int TICKS_TO_WARN_OF_VOLLEY = 25;
	public static final int SHOTS = 5;
	static final int TICKS_BETWEEN_SHOTS = 6;
	static final int REST = 50;
	/** Without shields it has nothing left to be careful for. */
	static final int REST_WHEN_OPEN = 30;
	/** Its last shield gone, it reels: the reward for breaking all four. */
	public static final int TICKS_TO_STAGGER = 70;
	private static final int WAVES_IN_A_ROW = 2;

	private Stage stage = Stage.STALKS;
	private int ticks;
	private int waves;

	/**
	 * @param near whether the foe is close enough for the wave to reach
	 * @param seen whether it could shoot at the foe
	 */
	public Beat tick(boolean near, boolean seen, boolean hasShields) {
		ticks++;
		switch (stage) {
			case STALKS -> {
				if (ticks < (hasShields ? REST : REST_WHEN_OPEN)) {
					return Beat.NOTHING;
				}
				if (near && (waves < WAVES_IN_A_ROW || !seen)) {
					waves++;
					enter(Stage.WARNS_OF_WAVE);
					return Beat.WARN_OF_WAVE;
				}
				if (seen) {
					waves = 0;
					enter(Stage.WARNS_OF_VOLLEY);
					return Beat.WARN_OF_VOLLEY;
				}
			}
			case WARNS_OF_WAVE -> {
				if (ticks >= TICKS_TO_WARN_OF_WAVE) {
					enter(Stage.STALKS);
					return Beat.WAVE;
				}
			}
			case WARNS_OF_VOLLEY -> {
				if (ticks >= TICKS_TO_WARN_OF_VOLLEY) {
					enter(Stage.VOLLEY);
				}
			}
			case VOLLEY -> {
				if (ticks % TICKS_BETWEEN_SHOTS == 0) {
					if (ticks >= SHOTS * TICKS_BETWEEN_SHOTS) {
						enter(Stage.STALKS);
					}
					return Beat.SHOT;
				}
			}
			case STAGGERS -> {
				if (ticks >= TICKS_TO_STAGGER) {
					enter(Stage.STALKS);
				}
			}
		}
		return Beat.NOTHING;
	}

	private void enter(Stage next) {
		stage = next;
		ticks = 0;
	}

	/** Whatever it was about to do is off. */
	public void stagger() {
		enter(Stage.STAGGERS);
	}

	public void calmDown() {
		waves = 0;
		enter(Stage.STALKS);
	}

	public Stage stage() {
		return stage;
	}
}
