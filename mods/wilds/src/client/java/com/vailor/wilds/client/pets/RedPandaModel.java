package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A low bear with a ringed brush of a tail. It rears up on its hips and holds both paws over its head. */
public final class RedPandaModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public RedPandaModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = root.getChild("tail");
		leftArm = body.getChild("left_arm");
		rightArm = body.getChild("right_arm");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -5, -9, 6, 6, 10), PartPose.offset(0, 19.5F, 4));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-3.5F, -3.5F, -5, 7, 5, 5)
				.texOffs(24, 16).addBox(-1.5F, -0.5F, -6.6F, 3, 2, 2), PartPose.offset(0, -3, -8));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(34, 16).mirror(side < 0)
					.addBox(-1, -2.5F, -0.5F, 2, 3, 1), PartPose.offsetAndRotation(side * 3, -3, -2.5F, 0, 0, side * 0.4F));
			body.addOrReplaceChild(name + "arm", CubeListBuilder.create().texOffs(40, 16).mirror(side < 0)
					.addBox(-1, 0, -1, 2, 4, 2), PartPose.offset(side * 1.9F, 0.5F, -7));
			root.addOrReplaceChild(name + "leg", CubeListBuilder.create().texOffs(48, 16).mirror(side < 0)
					.addBox(-1, 0, -1, 2, 4, 2), PartPose.offset(side * 1.9F, 20, 3.4F));
		}
		root.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(32, 0).addBox(-1.5F, -1.5F, 0, 3, 3, 10), PartPose.offsetAndRotation(0, 17, 4.5F, -0.2F, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState standing = new PetRenderState();
		standing.posing = true;
		return Map.of("paws up", standing);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		tail.yRot += Mth.sin(state.ageInTicks * 0.07F) * 0.15F;
		if (isPosing(state)) {
			stand(state.ageInTicks);
			return;
		}
		walk(state, 1.1F, leftArm, rightArm, leftLeg, rightLeg);
		tail.xRot += 0.15F * state.walkAnimationSpeed;
		head.xRot += 0.3F * state.bite;
		body.y += 3 * state.rest;
		head.y += 1.5F * state.rest;
		head.xRot += 0.2F * state.rest;
		tail.y += 5 * state.rest;
		tail.xRot += 0.2F * state.rest;
		tail.yRot += 1.2F * state.rest;
		for (ModelPart arm : new ModelPart[] {leftArm, rightArm}) {
			arm.xRot -= 1.5F * state.rest;
		}
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.y += 3 * state.rest;
			leg.xRot -= 1.5F * state.rest;
		}
	}

	private void stand(float age) {
		float sways = Mth.sin(age * 0.18F);
		body.xRot = -1.35F;
		body.zRot = sways * 0.06F;
		head.xRot += 1.3F;
		head.y -= 0.5F;
		head.z -= 0.8F;
		for (ModelPart arm : new ModelPart[] {leftArm, rightArm}) {
			// Beside its ears.
			arm.z -= 2;
			arm.y -= 1;
			arm.x *= 1.9F;
		}
		leftArm.xRot = -1.7F + sways * 0.15F;
		rightArm.xRot = -1.7F - sways * 0.15F;
		leftArm.yRot = -0.35F;
		rightArm.yRot = 0.35F;
		tail.xRot = -0.05F;
		tail.y += 4;
	}
}
