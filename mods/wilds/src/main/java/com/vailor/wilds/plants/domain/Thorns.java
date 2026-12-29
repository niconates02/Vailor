package com.vailor.wilds.plants.domain;

/** Who gets pricked by a thorny plant. Going slowly or covering your legs is the answer to thorns. */
public final class Thorns {
	/** Blocks per tick. Sneaking is about 0.065 and walking about 0.216. */
	public static final double CAREFUL_SPEED = 0.1;

	private Thorns() {
	}

	public static boolean prick(double horizontalSpeed, boolean legsCovered, boolean wildAnimal) {
		return horizontalSpeed > CAREFUL_SPEED && !legsCovered && !wildAnimal;
	}
}
