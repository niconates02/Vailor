package com.vailor.wilds.client.coast;

import com.vailor.wilds.client.behaviour.GestureRenderState;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.function.Consumer;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** What the animals of the coast show besides the usual gestures. All run from 0 to 1. */
public class CoastRenderState extends GestureRenderState {
	/** A sea otter on its back. */
	public float floating;
	/** A sea otter with a shell on its belly. Shown only while it floats. */
	public boolean shell;
	/** How full the pouch of a pelican is. */
	public float pouch;
	/** A pelican dropping on a fish, wings folded back. Goes with being airborne. */
	public float dive;
	/** What a gull has in its bill. Empty for all others. */
	public final ItemStackRenderState carried = new ItemStackRenderState();

	/** For the preview tool. */
	static CoastRenderState posing(Consumer<CoastRenderState> pose) {
		CoastRenderState state = new CoastRenderState();
		pose.accept(state);
		return state;
	}

	static CoastRenderState flying(Consumer<CoastRenderState> pose) {
		CoastRenderState state = posing(pose);
		state.shown = new Gestures.Shown(0, 0, 0, 1);
		return state;
	}
}
