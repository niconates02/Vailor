package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class OstrichRenderState extends LivingEntityRenderState {
	boolean saddled;
	/** 0 calm, 1 with its wings out, about to throw its rider. */
	float ruffled;
	/** 0 head up, 1 head in the sand. */
	float headDown;
	/** 0 on its feet, 1 sitting. */
	float sitting;
}
