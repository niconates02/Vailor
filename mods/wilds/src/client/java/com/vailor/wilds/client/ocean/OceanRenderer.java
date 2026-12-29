package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal;
import net.minecraft.world.phys.AABB;

/** The kit's renderer, telling the model about the animal's stance. */
final class OceanRenderer<T extends SeaAnimal> extends AnimalRenderer<T> {
	OceanRenderer(Parts parts) {
		super(parts);
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new OceanRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		OceanRenderState sea = (OceanRenderState) state;
		sea.stance = animal.shownStance();
		sea.taken = animal.taken(partialTicks);
	}

	/** Snouts, tails and flukes reach well beyond the box the game collides with. */
	@Override
	protected AABB getBoundingBoxForCulling(T animal, float partialTicks) {
		return super.getBoundingBoxForCulling(animal, partialTicks).inflate(animal.getBbWidth());
	}
}
