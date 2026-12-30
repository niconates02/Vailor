package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A plain small bird with a long bill, a red crown and a stiff tail, which props it up against a trunk. */
public class WoodpeckerModel extends GestureModel {
	private final ModelPart all;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public WoodpeckerModel(ModelPart root) {
		super(root);
		all = root.getChild("all");
		body = all.getChild("body");
		head = all.getChild("head");
		tail = body.getChild("tail");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = all.getChild("left_leg");
		rightLeg = all.getChild("right_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition all = mesh.getRoot().addOrReplaceChild("all", CubeListBuilder.create(), PartPose.offset(0, 21, 0));
		PartDefinition body = all.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -4, 4, 4, 7), PartPose.offsetAndRotation(0, -1.8F, 0.4F, -0.75F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(22, 8).addBox(-1.5F, 0, 0, 3, 1, 4), PartPose.offsetAndRotation(0, -1.6F, 2.6F, -0.1F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 11).addBox(0, 0, 0, 1, 3, 7), PartPose.offset(2, -2.2F, -2.8F));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 11).addBox(-1, 0, 0, 1, 3, 7), PartPose.offset(-2, -2.2F, -2.8F));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(16, 13).addBox(0, 0, 0, 8, 1, 5), PartPose.offset(2, -2, -3));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(16, 13).addBox(-8, 0, 0, 8, 1, 5), PartPose.offset(-2, -2, -3));
		all.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-2, -4, -2, 4, 4, 4, new CubeDeformation(0.05F))
				.texOffs(38, 0).addBox(-0.5F, -2, -5, 1, 1, 3)
				.texOffs(38, 5).addBox(-1, -4.5F, 0.4F, 2, 2, 2), PartPose.offset(0, -3.8F, -2));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 0).addBox(-0.5F, 0, -0.5F, 1, 3, 1);
		all.addOrReplaceChild("left_leg", leg, PartPose.offset(1.1F, 0, 0.5F));
		all.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.1F, 0, 0.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float drum = shown.threat();
		float cling = Math.min(1, shown.high() + drum);
		float air = shown.airborne() * (1 - cling);
		boolean flying = air > 0.3F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;

		// Upright on the bark, leaning on its tail.
		all.xRot -= 0.7F * cling;
		all.z += 0.6F * cling;
		tail.xRot -= 0.35F * cling;
		head.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air) * (1 - cling);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air) * (1 - cling);
		// Looks round, first one way and then the other.
		head.yRot += Math.clamp(Mth.sin(state.ageInTicks * 0.07F + state.phase) * 3, -1, 1) * 0.6F * (cling - drum);
		head.xRot += 0.35F * cling + (0.35F + Mth.sin(state.ageInTicks * 2.4F) * 0.4F) * drum;

		body.xRot += 0.75F * air;
		head.y += 1.6F * air;
		head.z -= 1.6F * air;
		// A few quick beats, then wings shut for a moment.
		float beat = Mth.sin(state.ageInTicks * 1.3F) * 0.9F;
		leftWing.zRot -= beat;
		rightWing.zRot += beat;
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * (1 - air) * (1 - cling);
		leftLeg.xRot += step + 1.2F * air;
		rightLeg.xRot -= step - 1.2F * air;

		body.xRot += 0.3F * state.bite;
		head.xRot += 0.7F * state.bite;
		// Head on its breast.
		head.xRot += 0.25F * state.rest;
		head.y += 0.8F * state.rest;
	}
}
