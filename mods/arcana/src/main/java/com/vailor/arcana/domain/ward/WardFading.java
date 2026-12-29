package com.vailor.arcana.domain.ward;

/** A ward that just ended, and why. */
public record WardFading(Ward ward, Reason reason) {
	public enum Reason {
		EXPIRED,
		ALTAR_LOST
	}
}
