package com.vailor.wilds.client.opensea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.client.ocean.OpenSeaRenderState;
import com.vailor.wilds.domain.opensea.Somersault;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The kit's renderer, telling the model what the animal is in the middle of. */
class OpenSeaRenderer<T extends OpenSeaAnimal> extends AnimalRenderer<T> {
	OpenSeaRenderer(Parts parts) {
		super(parts);
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new OpenSeaRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		OpenSeaRenderState sea = (OpenSeaRenderState) state;
		sea.hiding = animal.shown(Act.HIDING, partialTicks);
		sea.jetting = animal.shown(Act.JETTING, partialTicks);
		sea.feeding = Math.max(animal.shown(Act.FEEDING, partialTicks),
				Math.max(animal.shown(Act.LOOPING_UP, partialTicks), animal.shown(Act.LOOPING_DOWN, partialTicks)));
		Act act = animal.act();
		sea.somersault = act != Act.LOOPING_UP && act != Act.LOOPING_DOWN ? 0
				: (float) Somersault.turned(animal.actingFor(partialTicks)) * (act == Act.LOOPING_UP ? 1 : -1);
	}

	@Override
	protected void setupRotations(AnimalRenderState state, PoseStack pose, float bodyRot, float scale) {
		super.setupRotations(state, pose, bodyRot, scale);
		if (state instanceof OpenSeaRenderState sea && sea.somersault != 0) {
			float middle = state.boundingBoxHeight / 2 / scale;
			pose.translate(0, middle, 0);
			pose.rotateDegrees(Axis.XP, sea.somersault * Mth.RAD_TO_DEG);
			pose.translate(0, -middle, 0);
		}
	}

	/** Wings, tails and arms reach well beyond the box the game collides with. */
	@Override
	protected AABB getBoundingBoxForCulling(T animal, float partialTicks) {
		return super.getBoundingBoxForCulling(animal, partialTicks).inflate(animal.getBbWidth());
	}
}
