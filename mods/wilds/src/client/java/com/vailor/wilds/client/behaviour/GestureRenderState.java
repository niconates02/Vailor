package com.vailor.wilds.client.behaviour;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;

/** What the kit's state does not carry: gestures, and a chest on the back. */
public class GestureRenderState extends AnimalRenderState {
	public Gestures.Shown shown = Gestures.Shown.NONE;
	public boolean chest;
}
