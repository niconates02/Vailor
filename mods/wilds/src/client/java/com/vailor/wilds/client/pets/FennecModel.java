package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The smallest of foxes under the biggest of ears. Listening, it freezes with one paw up and its nose to the sand. */
public final class FennecModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public FennecModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = root.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -4, 4, 4, 8), PartPose.offset(0, 17.4F, 0));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-2.5F, -2.5F, -4, 5, 4, 4)
				.texOffs(18, 12).addBox(-1, -0.5F, -5.8F, 2, 2, 2), PartPose.offset(0, 15.4F, -3.4F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(26, 12).mirror(side < 0)
					.addBox(-2, -5, -0.5F, 4, 5, 1), PartPose.offsetAndRotation(side * 2.2F, -1.6F, -1.5F, 0, side * -0.2F, side * 0.45F));
			root.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().mirror(side < 0)
					.texOffs(36, 12).addBox(-0.5F, 0, -0.5F, 1, 5, 1)
					.texOffs(40, 12).addBox(-0.5F, 4, -1.5F, 1, 1, 2, new CubeDeformation(0.05F)), PartPose.offset(side * 1.3F, 19, -3));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().mirror(side < 0)
					.texOffs(46, 12).addBox(-1, -1, -1.5F, 2, 3, 3)
					.texOffs(56, 12).addBox(-0.5F, 2, -0.2F, 1, 3, 1)
					.texOffs(40, 12).addBox(-0.5F, 4, -1.3F, 1, 1, 2, new CubeDeformation(0.05F)), PartPose.offset(side * 1.2F, 19, 2.7F));
		}
		root.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(24, 0).addBox(-1.5F, -1.5F, 0, 3, 3, 8), PartPose.offsetAndRotation(0, 16.8F, 3.6F, -0.55F, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState pointing = new PetRenderState();
		pointing.posing = true;
		pointing.xRot = 60;
		return Map.of("pointing", pointing);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		// The ears are never still, and never do the same.
		leftEar.yRot += Mth.sin(state.ageInTicks * 0.11F) * 0.2F;
		rightEar.yRot += Mth.sin(state.ageInTicks * 0.083F + 2) * 0.2F;
		tail.yRot += Mth.sin(state.ageInTicks * 0.09F) * 0.12F;
		if (isPosing(state)) {
			float listens = Mth.sin(state.ageInTicks * 0.8F) * 0.05F;
			body.xRot += 0.16F;
			head.y += 1.3F;
			head.z -= 0.6F;
			// Upright, though the nose points down.
			leftEar.xRot -= 0.55F - listens;
			rightEar.xRot -= 0.55F + listens;
			leftEar.zRot -= 0.2F;
			rightEar.zRot += 0.2F;
			rightFront.xRot -= 1.1F;
			tail.xRot += 0.75F;
			return;
		}
		walk(state, 1.2F, leftFront, rightFront, leftHind, rightHind);
		tail.xRot += 0.35F * Math.min(1, state.walkAnimationSpeed);
		head.xRot += 0.3F * state.bite;
		// Curled up with its nose under the brush.
		body.y += 4.4F * state.rest;
		head.y += 5.6F * state.rest;
		head.x += 1.5F * state.rest;
		head.yRot -= 0.9F * state.rest;
		leftEar.xRot -= 0.5F * state.rest;
		rightEar.xRot -= 0.5F * state.rest;
		tail.y += 5 * state.rest;
		tail.x += 1.5F * state.rest;
		tail.xRot += 0.55F * state.rest;
		tail.yRot += 2.3F * state.rest;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += 4 * state.rest;
			leg.xRot -= 1.5F * state.rest;
		}
		leftHind.y -= 0.7F * state.rest;
		rightHind.y -= 0.7F * state.rest;
	}
}
