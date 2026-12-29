package com.vailor.kingdom.domain.person;

import java.util.Locale;

/** Something that passed between two people and changed how they feel about each other. The names are saved, so they never change. */
public enum Deed {
	GOOD_TALK(0),
	SHARED_MEAL(0.06),
	/** Did their work within sight of each other for a while. */
	WORKED_TOGETHER(0.035),
	/** Faced the same danger and won. */
	STOOD_BY(0.12),
	RESCUED(0.4),
	MADE_UP(0.25),
	BROUGHT_TOGETHER(0.1),
	/** Ran for it while the other was struck down. */
	LEFT_BEHIND(-0.3),
	/** Ate the last of the food when the other had none. */
	LAST_MEAL(-0.2),
	/** Ate what the other cannot stand, right beside them. */
	TASTE(-0.12),
	/** Idled while the other worked. */
	SLACKING(-0.15);

	private final double warmer;

	Deed(double warmer) {
		this.warmer = warmer;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** How much better, or worse, they like each other for it. */
	public double warmer() {
		return warmer;
	}

	/** Whether two people can fall out over it. */
	public boolean isGrievance() {
		return warmer < 0;
	}
}
