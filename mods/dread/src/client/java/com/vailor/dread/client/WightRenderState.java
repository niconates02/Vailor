package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

/** For all three wights and the Latchwight, their kin. Each uses what it needs. */
final class WightRenderState extends LivingEntityRenderState {
	Attire attire = Attire.of(0);
	/** From 0 to 1 over the course of a blow or a knock, 0 the rest of the time. */
	float strike;
	/** How far it leans out from behind a trunk: 1 to its own right, -1 to its left. */
	float lean;
	/** 0 while it stalks, 1 in a hunt. */
	float hunt;
	/** Latchwight: 0 at its full height, 1 folded under a lintel. */
	float bend;
	/** Latchwight: how far its jaw has dropped, from 0 to 1. Only once it was let in. */
	float agape;
	/** The one it looks like, as that one's own renderer would draw it, or null. */
	@Nullable LivingEntityRenderState imitated;
}
