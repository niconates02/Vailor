package com.vailor.wilds.domain.pets;

/** A hedgehog stays rolled up until some time after the last thing that frightened it. */
public record Curl(long until) {
	static final int STAYS_FOR = 80;
	/** Share of a blow that gets through the spines. */
	static final float THROUGH = 0.35F;
	static final double MONSTER = 6;
	static final double RUNNER = 4;
	static final double STRANGER = 2.5;

	public static final Curl OPEN = new Curl(0);

	public boolean isCurled(long now) {
		return now < until;
	}

	public Curl frightened(long now) {
		return new Curl(now + STAYS_FOR);
	}

	public static float hurt(float damage, boolean curled) {
		return curled ? damage * THROUGH : damage;
	}

	public static boolean isMonsterTooClose(double distance) {
		return distance < MONSTER;
	}

	/** Its owner never frightens it. Others do by running, and one it does not trust by coming close upright. */
	public static boolean isPersonTooClose(double distance, boolean owner, boolean running, boolean careful, boolean tame) {
		return !owner && (running && distance < RUNNER || !tame && !careful && distance < STRANGER);
	}
}
