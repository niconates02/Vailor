package com.vailor.encore.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

final class TuffGolemRenderState extends LivingEntityRenderState {
	/** 0 a statue, 1 wide awake. */
	float awake;
	/** 0 its treasure held before its chest, 1 carried on its head. */
	float lift;
	int cloak = -1;
	/** A block in the hand is drawn at half the size of a flat item, so it needs to be larger. */
	boolean showsBlock;
	final ItemStackRenderState treasure = new ItemStackRenderState();
}
