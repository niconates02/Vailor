package com.vailor.encore.domain.firefly;

/** When the lights of a swarm are on. Every four share a beat and take turns, so that some are on at any time. */
public final class Glow {
	/** The lights of one swarm. */
	public static final int LIGHTS = 16;
	/** Brighter than this, nobody would see them. */
	private static final int DARK_ENOUGH = 9;
	private static final int FOUR = 4;
	private static final double SHARP = 2.2;

	private Glow() {
	}

	/** @param sky light from the sky that arrives, less at night */
	public static boolean isLit(int sky) {
		return sky <= DARK_ENOUGH;
	}

	/** @return 0 out, 1 brightest */
	public static float of(int light, float age) {
		double beat = 0.06 + light / FOUR * 0.012;
		double wave = Math.sin(age * beat + light % FOUR * Math.PI / 2 + light * 0.35);
		return (float) Math.clamp(wave * SHARP, 0, 1);
	}
}
