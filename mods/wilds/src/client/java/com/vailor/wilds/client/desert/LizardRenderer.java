package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.domain.desert.LostTail;
import com.vailor.wilds.infrastructure.desert.Lizard;

/** Shows how much of the tail there is. */
final class LizardRenderer extends DesertRenderer<Lizard> {
	LizardRenderer(Parts parts) {
		super(parts);
	}

	@Override
	public void extractRenderState(Lizard animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		((DesertRenderState) state).tail = animal.tail() / (float) LostTail.WHOLE;
	}
}
