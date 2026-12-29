package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class TarrierRenderState extends LivingEntityRenderState {
	/** From 0 to 1 over the course of a blow, 0 the rest of the time. */
	float strike;
}
