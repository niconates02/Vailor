package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class MeerkatRenderState extends LivingEntityRenderState {
	/** 0 on all fours, 1 on its hind legs. */
	float upright;
	/** 0 out, 1 down the hole. */
	float underground;
}
