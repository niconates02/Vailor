package com.vailor.wilds.client;

import com.vailor.wilds.domain.HerdMood;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ThrumhornRenderState extends LivingEntityRenderState {
	public HerdMood mood = HerdMood.GRAZING;
	public float headDown;
}
