package com.vailor.dread.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;

final class SnuffwickRenderState extends LivingEntityRenderState {
	/** How hard it draws on a flame, from 0 to 1. */
	float draw;
	/** How far it has shrunk from light, from 0 to 1. */
	float recoil;
	float strike;
	/** How its feet and front are turned in the room. */
	Quaternionf turned = new Quaternionf();
}
