package com.vailor.wilds.infrastructure.coast;

import net.minecraft.util.Mth;

/** Something that is either so or not, drawn as if it took a moment. Client only. */
final class Eased {
	private final float speed;
	private float now;
	private float before;

	Eased(float speed) {
		this.speed = speed;
	}

	void tick(boolean on) {
		before = now;
		now = Math.clamp(now + (on ? speed : -speed), 0F, 1F);
	}

	float at(float partialTick) {
		return Mth.lerp(partialTick, before, now);
	}
}
