package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

final class RascalRenderState extends LivingEntityRenderState {
	/** 0 upright, 1 huddled in its hiding place. */
	float crouch;
	/** Whether it is showing where it will run. */
	boolean tells;
	boolean hasPresent = true;
	/** A pickaxe, to make whoever found it curious. */
	final ItemStackRenderState bait = new ItemStackRenderState();
}
