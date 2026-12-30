package com.vailor.stonewake.domain;

/** What its owner last told a golem. */
public enum Order {
	/** Goes where its owner goes. */
	FOLLOW,
	/** The place where it was told is its home. It does its work around there. */
	HOME,
	/** Stands still where it is. */
	REST;

	public Order next() {
		return values()[(ordinal() + 1) % values().length];
	}

	/** What is saved with a golem. Whatever nobody knows any more means the harmless thing: staying about. */
	public static Order byName(String name) {
		for (Order order : values()) {
			if (order.name().equals(name)) {
				return order;
			}
		}
		return HOME;
	}
}
