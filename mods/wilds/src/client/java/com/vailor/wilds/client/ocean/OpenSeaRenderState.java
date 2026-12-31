package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalRenderState;

/** What the manta ray, whale shark, jellyfish and octopus want to know beyond the ordinary. Most run from 0 to 1. */
public class OpenSeaRenderState extends AnimalRenderState {
	/** Octopus: pressed flat against the ground. */
	public float hiding;
	/** Octopus: shooting through the water, head first and arms behind. */
	public float jetting;
	/** Whale shark and manta ray: straining the water with an open mouth. */
	public float feeding;
	/** Jellyfish: how far its bell is drawn together. Below 0 it pulses by itself. */
	public float squeeze = -1;
	/** Jellyfish: the light of its bell in the dark. */
	public float glow;
	/** Jellyfish: lies on dry ground. */
	public boolean stranded;
	/** Manta ray: how far round it is in a somersault, in radians, and below 0 if it began downwards. The renderer applies it. */
	public float somersault;

	/** Deep squids: how far the body leans forward from upright, in radians. The usual way to swim is with the tip of the mantle ahead. */
	public float tilt = 1.45F;
	/** Deep squids: how far the arms are opened by a stroke. */
	public float stroke;
	/** Deep squids: arms spread and tentacles raised against somebody. */
	public float warning;
	/** Deep squids: tentacles shot out straight. */
	public float reaching;
	/** Deep squids: arms closed round somebody. */
	public float wrapping;

	/** The same state, or one at rest for a renderer that does not fill this class. */
	static OpenSeaRenderState of(AnimalRenderState state) {
		return state instanceof OpenSeaRenderState sea ? sea : AT_REST;
	}

	private static final OpenSeaRenderState AT_REST = new OpenSeaRenderState();
}
