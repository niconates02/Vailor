package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Base of models drawn by {@link PetRenderer}. The preview tool only knows the kit's state, so there
 * the "in water" pose stands for flying or for the animal's special posture.
 */
public abstract class PetModel extends AnimalModel {
	protected PetModel(ModelPart root) {
		super(root);
	}

	protected static float spread(AnimalRenderState state) {
		return state instanceof PetRenderState pet ? pet.spread : state.swimming ? 1 : 0;
	}

	protected static boolean isPosing(AnimalRenderState state) {
		return state instanceof PetRenderState pet ? pet.posing : state.swimming;
	}

	protected static boolean isOnShoulder(AnimalRenderState state) {
		return state instanceof PetRenderState pet && pet.onShoulder;
	}

	protected static boolean isCarrying(AnimalRenderState state) {
		return state instanceof PetRenderState pet && !pet.carried.isEmpty();
	}
}
