package com.vailor.wilds.infrastructure.behaviour;

import net.minecraft.world.entity.LivingEntity;

/** How heavy animals land. */
public final class Footing {
	/** Below this a landing never turns farmland to dirt. */
	private static final double GENTLE = 0.5;
	/** An ordinary step down, or a jump. */
	private static final double A_STEP = 1.6;

	private Footing() {
	}

	/** Every step down a block counts as a fall and tramples farmland. For these animals it does not. */
	public static void land(LivingEntity animal, boolean onGround, Runnable landing) {
		if (onGround && animal.fallDistance > GENTLE && animal.fallDistance <= A_STEP) {
			animal.fallDistance = GENTLE;
		}
		landing.run();
	}
}
