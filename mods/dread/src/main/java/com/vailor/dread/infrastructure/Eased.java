package com.vailor.dread.infrastructure;

import net.minecraft.util.Mth;

/** Something a client shows that moves gently towards what the server last said. */
public final class Eased {
	private final float step;
	private float now;
	private float before;

	/** @param step how much of the way from 0 to 1 it goes in a tick */
	Eased(float step) {
		this.step = step;
	}

	void set(float value) {
		now = before = value;
	}

	void follow(float target) {
		before = now;
		now = Mth.approach(now, target, step);
	}

	public float at(float partialTick) {
		return Mth.lerp(partialTick, before, now);
	}
}
