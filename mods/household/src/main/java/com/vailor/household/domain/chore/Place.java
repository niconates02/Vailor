package com.vailor.household.domain.chore;

import com.vailor.household.domain.Spot;

/** A block that was shown, and the face it was clicked on. */
public record Place(Spot spot, Side side) {
	public boolean isAt(Place other) {
		return spot.equals(other.spot);
	}
}
