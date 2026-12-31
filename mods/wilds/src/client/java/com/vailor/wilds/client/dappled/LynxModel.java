package com.vailor.wilds.client.dappled;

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

/** A cat on long legs, higher behind than in front, with tufted ears, a ruff and a stub of a tail. */
public class LynxModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightHindLeg;

	public LynxModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = body.getChild("tail");
		leftFrontLeg = root.getChild("left_front_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightHindLeg = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/dappled.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -3.5F, -7, 7, 7, 14), PartPose.offsetAndRotation(0, 12, 0.5F, -0.06F, 0, 0));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 21).addBox(-3.5F, -3, -4, 7, 5, 5)
				.texOffs(24, 21).addBox(-1.5F, -0.2F, -5.8F, 3, 2, 2)
				.texOffs(24, 26).addBox(-4.5F, -1.6F, -0.8F, 9, 5, 2), PartPose.offset(0, 9.5F, -7));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(34, 21).addBox(-1, -3, -0.5F, 2, 3, 1)
				.texOffs(40, 21).addBox(-0.5F, -4, -0.5F, 1, 1, 1), PartPose.offsetAndRotation(2.4F, -2.8F, -1.2F, 0, 0, 0.12F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(34, 21).addBox(-1, -3, -0.5F, 2, 3, 1)
				.texOffs(40, 21).addBox(-0.5F, -4, -0.5F, 1, 1, 1), PartPose.offsetAndRotation(-2.4F, -2.8F, -1.2F, 0, 0, -0.12F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(46, 21).addBox(-1, -1, 0, 2, 2, 4), PartPose.offsetAndRotation(0, -2.2F, 6.6F, -0.35F, 0, 0));
		root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
				.texOffs(0, 36).addBox(-1.5F, 0, -1.5F, 3, 9, 3), PartPose.offset(2.1F, 15, -4.8F));
		root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().mirror()
				.texOffs(0, 36).addBox(-1.5F, 0, -1.5F, 3, 9, 3), PartPose.offset(-2.1F, 15, -4.8F));
		root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
				.texOffs(12, 36).addBox(-1.5F, -1, -2, 3, 11, 4), PartPose.offset(2.1F, 14, 5.6F));
		root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().mirror()
				.texOffs(12, 36).addBox(-1.5F, -1, -2, 3, 11, 4), PartPose.offset(-2.1F, 14, 5.6F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		look(head, state);
		walk(state, 1, leftFrontLeg, rightFrontLeg, leftHindLeg, rightHindLeg);
		tail.yRot += Mth.sin(state.ageInTicks * 0.1F) * 0.2F;
		head.xRot += 0.4F * state.bite;
		// Flat to the ground before it leaps.
		float low = shown.low();
		body.y += 3 * low;
		head.y += 4 * low;
		head.z -= low;
		for (ModelPart leg : new ModelPart[] {leftFrontLeg, rightFrontLeg}) {
			leg.y += 2.6F * low;
			leg.xRot = leg.xRot * (1 - 0.5F * low) - 0.45F * low;
		}
		for (ModelPart leg : new ModelPart[] {leftHindLeg, rightHindLeg}) {
			leg.y += 2.6F * low;
			leg.xRot = leg.xRot * (1 - 0.5F * low) + 0.4F * low;
		}
		// Ears back, tufts and all.
		leftEar.xRot -= 0.9F * shown.threat();
		rightEar.xRot -= 0.9F * shown.threat();
		lieDown(state.rest, 8.3F, 1.5F, body, leftFrontLeg, rightFrontLeg, leftHindLeg, rightHindLeg);
		head.y += 8 * state.rest;
	}
}
