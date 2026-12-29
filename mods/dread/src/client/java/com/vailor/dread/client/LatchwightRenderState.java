package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class LatchwightRenderState extends LivingEntityRenderState {
	/** 0 at its full height, 1 folded under a lintel. */
	float bend;
	/** How far its face stands open, from 0 to 1. Only when it is inside. */
	float agape;
	/** From 0 to 1 over the course of a knock or a blow, 0 the rest of the time. */
	float strike;
}
