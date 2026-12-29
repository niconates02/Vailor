package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class GreatHungerRenderState extends LivingEntityRenderState {
	/** 1 in the ground, 0 on its feet. */
	float sunk;
	/** 1 with only its flat top showing, 0 with its eyes above the ground. */
	float hidden;
	/** 0 shut, 1 wide open. */
	float jaw;
	/** The colour of the ground it hides in. */
	int ground = -1;
}
