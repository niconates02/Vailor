package com.vailor.stonewake.client;

import com.vailor.stonewake.domain.obsidian.Look;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Each number runs from 0 to 1. */
final class ObsidianGolemRenderState extends LivingEntityRenderState {
	Look look = Look.BULL;
	float resting;
	/** How far its walk has become a run. */
	float running;
	/** Arms before its chest, against a blast. */
	float covering;
	/** Its blow, from the start to the end. */
	float blow;
	/** From the moment somebody mends it to the end of its thanks. */
	float mending;
	/** How brightly its cracks burn while they close. */
	float healing;
}
