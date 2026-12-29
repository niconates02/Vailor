package com.vailor.machina.domain.drive;

/** What a whole train is doing, and if it does not turn, why. Order is synced by index. */
public enum DriveState {
	/** No source. */
	STILL,
	TURNING,
	/** More load than strength. */
	STALLED,
	/** Sources turn it opposite ways. */
	FIGHTING,
	/** A ring of gears asks one part to turn two ways or at two speeds. */
	LOCKED,
	/** Geared up past what the parts can take. */
	TOO_FAST;

	public boolean jammed() {
		return this == FIGHTING || this == LOCKED || this == TOO_FAST;
	}
}
