package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.behaviour.GestureRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;

/** Adds what only small life has to show. */
public class DesertRenderState extends GestureRenderState {
	/** 0 to 1, how brightly it shines at night. */
	public float glow;
	/** 0 to 1, how much of a lizard's tail there is. */
	public float tail = 1;

	/** For the preview tool. */
	static DesertRenderState threatening() {
		return showing(new Gestures.Shown(1, 0, 0, 0));
	}

	static DesertRenderState raised() {
		return showing(new Gestures.Shown(0, 0, 1, 0));
	}

	static DesertRenderState lowered() {
		return showing(new Gestures.Shown(0, 1, 0, 0));
	}

	static DesertRenderState flying() {
		return showing(new Gestures.Shown(0, 0, 0, 1));
	}

	private static DesertRenderState showing(Gestures.Shown shown) {
		DesertRenderState state = new DesertRenderState();
		state.shown = shown;
		return state;
	}

	static DesertRenderState running(float speed) {
		DesertRenderState state = new DesertRenderState();
		state.walkAnimationSpeed = speed;
		state.walkAnimationPos = 2;
		return state;
	}
}
