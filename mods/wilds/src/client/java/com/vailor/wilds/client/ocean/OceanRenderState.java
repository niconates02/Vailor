package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;

/** Adds the stance of a sea animal. */
public class OceanRenderState extends AnimalRenderState {
	public Stance stance = Stance.NONE;
	/** How far it is into the stance, 0 to 1. */
	public float taken;

	/** 0 to 1 for the stance asked about, 0 for any other. */
	static float in(AnimalRenderState state, Stance stance) {
		return state instanceof OceanRenderState sea && sea.stance == stance ? sea.taken : 0;
	}

	/** For the preview tool. */
	static OceanRenderState posing(Stance stance) {
		OceanRenderState state = new OceanRenderState();
		state.stance = stance;
		state.taken = 1;
		return state;
	}
}
