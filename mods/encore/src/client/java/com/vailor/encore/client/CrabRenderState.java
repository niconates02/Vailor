package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class CrabRenderState extends LivingEntityRenderState {
	/** Size of its big claw, 0 to 1. */
	float claw = 1;
	float buried;
	float waving;
	float pinch;
}
