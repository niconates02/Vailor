package com.vailor.encore.domain.ostrich;

/** How close a ridden ostrich is to throwing its rider. Fright builds up, so there is time to turn away. */
public final class Nerves {
	/** Ticks beside something frightening until it bucks. */
	static final int HOLDS_FOR = 50;
	private static final double CALMS_AT = 0.5;
	private static final double FROM_PAIN = 0.4;
	private double fright;

	/** One tick. True when it throws its rider, after which it starts afresh. */
	public boolean tick(boolean frightened) {
		fright = Math.max(0, fright + (frightened ? 1.0 : -CALMS_AT) / HOLDS_FOR);
		return bucks();
	}

	/** It was hurt. */
	public boolean pain() {
		fright += FROM_PAIN;
		return bucks();
	}

	private boolean bucks() {
		if (fright < 1 - 1e-9) {
			return false;
		}
		fright = 0;
		return true;
	}

	/** Shows its rider that something is wrong. */
	public boolean isUneasy() {
		return fright > 0.1;
	}
}
