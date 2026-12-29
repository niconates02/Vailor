package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

final class BarnacleRenderState extends LivingEntityRenderState {
	/** 0 shut, 1 wide open. */
	float jaw;
	/** From its feet to its mouth. */
	Vec3 mouth = Vec3.ZERO;
	/** From its mouth to the tip of its tongue, zero when it is in. */
	Vec3 tongue = Vec3.ZERO;
}
