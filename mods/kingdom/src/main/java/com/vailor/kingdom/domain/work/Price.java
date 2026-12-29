package com.vailor.kingdom.domain.work;

/**
 * What something is worth.
 *
 * @param item an item, or a tag with {@code #} in front
 * @param count how many are sold for that many emeralds. The town pays the same for a quarter more.
 */
public record Price(String item, int count, int emeralds) {
	/** How many the town wants for its emeralds when it is buying. */
	public int bought() {
		return Math.min(64, count + (count + 3) / 4);
	}
}
