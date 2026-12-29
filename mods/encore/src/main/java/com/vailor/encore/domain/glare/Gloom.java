package com.vailor.encore.domain.glare;

/**
 * How dark a place is, and whether monsters could stand up in it.
 *
 * @param room there is a floor to stand on and air to stand in
 */
public record Gloom(int blockLight, int skyLight, boolean room) {
	/** Under open sky the light comes and goes by itself, and no torch is wanted there. */
	private static final int OPEN_SKY = 8;

	public boolean isDark() {
		return blockLight == 0 && skyLight < OPEN_SKY;
	}

	public boolean breedsMonsters() {
		return isDark() && room;
	}
}
