package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class VultureRenderState extends LivingEntityRenderState {
	/** 0 with folded wings, 1 in full flight. */
	float spread;
	float peck;
}
