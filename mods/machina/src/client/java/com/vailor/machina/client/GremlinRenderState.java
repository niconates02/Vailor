package com.vailor.machina.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class GremlinRenderState extends LivingEntityRenderState {
	GremlinLook look = GremlinLook.ALL.getFirst();
	/** Only those that work for somebody have one. */
	boolean tool;
	/** From 0, idle, to 1, hammering away. */
	float work;
	/** From 0 to 1: how hard it laughs. */
	float glee;
}
