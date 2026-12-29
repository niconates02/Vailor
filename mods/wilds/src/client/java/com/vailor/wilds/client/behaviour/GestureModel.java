package com.vailor.wilds.client.behaviour;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Shared by the models of the savanna. */
public abstract class GestureModel extends AnimalModel {
	protected GestureModel(ModelPart root) {
		super(root);
	}

	protected static Gestures.Shown shown(AnimalRenderState state) {
		return state instanceof GestureRenderState savanna ? savanna.shown : Gestures.Shown.NONE;
	}

	protected static boolean hasChest(AnimalRenderState state) {
		return state instanceof GestureRenderState savanna && savanna.chest;
	}

	/** Four legs of one shape, named left_front_leg and so on, standing at the given distances from the middle. */
	protected static void legs(PartDefinition root, CubeListBuilder front, CubeListBuilder hind, float frontTop, float hindTop,
			float side, float frontZ, float hindZ) {
		root.addOrReplaceChild("left_front_leg", front, PartPose.offset(side, frontTop, frontZ));
		root.addOrReplaceChild("right_front_leg", front, PartPose.offset(-side, frontTop, frontZ));
		root.addOrReplaceChild("left_hind_leg", hind, PartPose.offset(side, hindTop, hindZ));
		root.addOrReplaceChild("right_hind_leg", hind, PartPose.offset(-side, hindTop, hindZ));
	}

	/** Lies down: the body sinks by {@code depth} and the legs fold out in front and behind. */
	protected static void lieDown(float rest, float depth, float fold, ModelPart body, ModelPart leftFront, ModelPart rightFront,
			ModelPart leftHind, ModelPart rightHind) {
		body.y += depth * rest;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront}) {
			leg.y += depth * rest;
			leg.xRot -= fold * rest;
		}
		for (ModelPart leg : new ModelPart[] {leftHind, rightHind}) {
			leg.y += depth * rest;
			leg.xRot -= fold * rest;
			leg.z += 2 * rest;
		}
	}
}
