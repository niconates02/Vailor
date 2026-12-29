package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

final class ConjuredIceRenderState extends EntityRenderState {
	/** In blocks, from the ice down to the ground. */
	float shadowBelow;
	/** 0 none, 1 dark: it is about to fall right here. */
	float shadow;
	/** Whether it is about to fall or falling. */
	boolean shakes;
}
