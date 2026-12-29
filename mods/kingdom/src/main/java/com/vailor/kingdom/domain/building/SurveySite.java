package com.vailor.kingdom.domain.building;

import org.jspecify.annotations.Nullable;
import com.vailor.kingdom.domain.style.Look;
import com.vailor.kingdom.domain.Spot;

/** The world as a survey sees it. Must answer UNKNOWN rather than load anything. */
@FunctionalInterface
public interface SurveySite {
	Cell at(Spot spot);

	/** For a chair: the place behind it, at the height of a head. Null for everything else. */
	default @Nullable Spot behindChair(Spot spot) {
		return null;
	}

	default boolean isBanner(Spot spot) {
		return false;
	}

	/** How the block there looks from inside or outside. Null for air, furniture and whatever says nothing about the house. */
	default @Nullable Look look(Spot spot) {
		return null;
	}
}
