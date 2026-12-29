package com.vailor.encore.domain.meerkat;

/** Whether a meerkat may heap up a burrow at a spot. It only ever fills air above loose sand. */
public record DigLeave(boolean looseGround, boolean airAbove, boolean griefingAllowed, boolean burrowNearby) {
	public boolean isGiven() {
		return looseGround && airAbove && griefingAllowed && !burrowNearby;
	}
}
