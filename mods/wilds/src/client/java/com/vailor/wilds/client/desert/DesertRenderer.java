package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.world.phys.AABB;

/** The kit's renderer, plus gestures. */
class DesertRenderer<T extends WildAnimal> extends AnimalRenderer<T> {
	DesertRenderer(Parts parts) {
		super(parts);
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new DesertRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		((DesertRenderState) state).shown = animal instanceof Gestures.Owner owner ? owner.gestures().shown(partialTicks) : Gestures.Shown.NONE;
	}

	/** Tails reach well beyond the box the game collides with. */
	@Override
	protected AABB getBoundingBoxForCulling(T animal, float partialTicks) {
		return super.getBoundingBoxForCulling(animal, partialTicks).inflate(animal.getBbWidth());
	}
}
