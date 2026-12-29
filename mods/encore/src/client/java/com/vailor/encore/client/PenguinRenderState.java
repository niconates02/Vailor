package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class PenguinRenderState extends LivingEntityRenderState {
	boolean swimming;
	/** 0 on its feet, 1 on its belly over the ice. */
	float sliding;
	/** 0 by itself, 1 pressed against the others. */
	float huddled;
	/** 0 beak still, 1 in the middle of a peck. */
	float peck;
}
