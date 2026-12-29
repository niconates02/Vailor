package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class WildfireRenderState extends LivingEntityRenderState {
	int shields;
	/** 1 shields lifted, about to slam. */
	float raised;
	/** 1 shields apart, about to shoot. */
	float opened;
	/** 1 reeling. */
	float slumped;
}
