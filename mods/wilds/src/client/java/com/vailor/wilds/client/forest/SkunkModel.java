package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Low in front, high behind, and a plume of a tail bigger than the rest of it. */
public class SkunkModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart plume;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public SkunkModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		plume = tail.getChild("plume");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Turns about the front paws, for the handstand. Highest over the hips.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -4.5F, -1, 6, 6, 10), PartPose.offsetAndRotation(0, 20, -4, 0.14F, 0, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(32, 0).addBox(-2, -2, -4, 4, 4, 4)
				.texOffs(48, 0).addBox(-1, 0, -6, 2, 2, 2)
				.texOffs(56, 0).addBox(-2.5F, -2.5F, -2, 1, 1, 1)
				.texOffs(56, 0).mirror().addBox(1.5F, -2.5F, -2, 1, 1, 1), PartPose.offsetAndRotation(0, -1.5F, -1, -0.05F, 0, 0));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-1.5F, -1.5F, 0, 3, 3, 5), PartPose.offsetAndRotation(0, -2.8F, 7.8F, 0.75F, 0, 0));
		tail.addOrReplaceChild("plume", CubeListBuilder.create()
				.texOffs(16, 16).addBox(-2.5F, -2.5F, 0, 5, 5, 8), PartPose.offsetAndRotation(0, 0, 3.5F, -0.95F, 0, 0));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 8).addBox(-1, -1, -1, 2, 5, 2);
		legs(root, leg, leg, 20, 20, 1.6F, -3.5F, 3.4F);
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		look(head, state);
		walk(state, 1.2F, leftFront, rightFront, leftHind, rightHind);
		body.zRot += Mth.cos(state.walkAnimationPos * 0.6662F) * 0.12F * state.walkAnimationSpeed;
		tail.yRot += Mth.sin(state.ageInTicks * 0.08F) * 0.15F;
		plume.yRot += Mth.sin(state.ageInTicks * 0.08F - 0.8F) * 0.15F;

		// Up on its hands, tail over its head, legs in the air.
		float up = shown.threat();
		float stamp = Math.max(0, Mth.sin(state.ageInTicks * 0.52F)) * up;
		body.xRot -= -1.05F * up;
		body.y -= 1.2F * stamp;
		head.xRot -= 1.35F * up;
		tail.xRot += 0.55F * up;
		plume.xRot += 0.75F * up;
		plume.xScale = 1 + 0.25F * up;
		leftFront.xRot -= 0.35F * stamp;
		rightFront.xRot += 0.35F * stamp;
		for (ModelPart leg : new ModelPart[] {leftHind, rightHind}) {
			leg.y -= 7.2F * up;
			leg.z -= 3.6F * up;
			leg.xRot += 1.5F * up;
		}
		leftHind.zRot -= 0.5F * up;
		rightHind.zRot += 0.5F * up;

		head.xRot += 0.5F * shown.low();
		head.y += 1.5F * shown.low();
		lieDown(state.rest, 2.6F, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
		tail.yRot += 1.1F * state.rest;
		plume.yRot += 1.2F * state.rest;
		tail.xRot -= 0.8F * state.rest;
		plume.xRot += 0.8F * state.rest;
	}
}
