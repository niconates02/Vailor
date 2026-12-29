package com.vailor.encore.domain.rascal;

/** A player gets one present a day, however many rascals they find. */
public final class PresentAllowance {
	public static final long TICKS_BETWEEN = 24_000;

	private PresentAllowance() {
	}

	/** A last present in the future means the clock was set back. That should not lock anyone out. */
	public static boolean allows(Long last, long now) {
		return last == null || last > now || now - last >= TICKS_BETWEEN;
	}
}
