package com.vailor.harvest.domain.cooking;

/** The chapters of the cookbook. */
public enum Family {
	BREADS, SOUPS, PIES, ROASTS, BREAKFASTS, FISH, SWEETS, DRINKS, PRESERVES, FEASTS;

	/** Preserves are plain, so nobody tires of them. */
	public boolean growsDull() {
		return this != PRESERVES;
	}
}
