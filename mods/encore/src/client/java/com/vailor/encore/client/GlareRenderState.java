package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

final class GlareRenderState extends LivingEntityRenderState {
	/** 0 content, 1 as grumpy as it gets. */
	float sulk;
	final ItemStackRenderState torch = new ItemStackRenderState();
}
