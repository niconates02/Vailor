package com.vailor.wilds.client.plants;

import net.minecraft.client.renderer.entity.state.FallingBlockRenderState;
import net.minecraft.world.phys.Vec3;

public final class TumbleweedRenderState extends FallingBlockRenderState {
	float roll;
	Vec3 heading = Vec3.X_AXIS;
}
