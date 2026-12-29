package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class UndermireRenderState extends LivingEntityRenderState {
	/** 0 a hump in the mud, 1 standing at its full height. */
	float rear;
	/** 0 upright, 1 thrown down flat in front of itself. */
	float fall;
	/** 0 asleep, 1 listening. */
	float alert;
}
