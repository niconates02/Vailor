package com.vailor.stonewake.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Of the hay, the clay and the mossy golem. Unless it says otherwise, a number runs from 0 to 1. */
final class GolemRenderState extends LivingEntityRenderState {
	/** Standing still by order. */
	float resting;
	/** The hay golem harvests, the mossy golem heals. */
	float working;
	/** The clay golem's blow, from its start to its end. */
	float blow;
	/** The hay golem's bundle, 0 to 3, or the clay golem's leads, 0 to 4. */
	int load;
}
