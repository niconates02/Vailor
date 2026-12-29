package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

final class SemblantRenderState extends LivingEntityRenderState {
	/** The animal as its own renderer would draw it, or null once the shape is gone. */
	@Nullable LivingEntityRenderState worn;
	/** 0 while worn, 1 in the true form. */
	float shed;
	/** 0 standing, 1 flat on the ground with its limbs drawn in. */
	float bent;
	/** From 0 to 1 over the course of a blow, 0 the rest of the time. */
	float strike;
}
