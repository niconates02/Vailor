package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class CortegeRenderState extends LivingEntityRenderState {
	/** How far it has turned its lantern on somebody, from 0 to 1. */
	float turned;
	/** From 0 to 1 over the course of a touch, 0 the rest of the time. */
	float reach;
	/** How bowed this one is, from 0 to 1, and to which side it leans, from -1 to 1. No two are the same. */
	float stoop;
	float lean;
	float size = 1;
}
