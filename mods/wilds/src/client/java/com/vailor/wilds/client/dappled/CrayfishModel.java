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

/** A lobster the size of a hand. Walks forward slowly and leaves backward in a hurry. */
public class CrayfishModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart fan;
	private final ModelPart leftFeeler;
	private final ModelPart rightFeeler;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftClaw;
	private final ModelPart rightClaw;
	private final ModelPart leftLeg1;
	private final ModelPart rightLeg1;
	private final ModelPart leftLeg2;
	private final ModelPart rightLeg2;
	private final ModelPart leftLeg3;
	private final ModelPart rightLeg3;

	public CrayfishModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		tail = body.getChild("tail");
		fan = tail.getChild("fan");
		leftFeeler = body.getChild("left_feeler");
		rightFeeler = body.getChild("right_feeler");
		leftArm = body.getChild("left_arm");
		rightArm = body.getChild("right_arm");
		leftClaw = leftArm.getChild("left_claw");
		rightClaw = rightArm.getChild("right_claw");
		leftLeg1 = body.getChild("left_leg_1");
		rightLeg1 = body.getChild("right_leg_1");
		leftLeg2 = body.getChild("left_leg_2");
		rightLeg2 = body.getChild("right_leg_2");
		leftLeg3 = body.getChild("left_leg_3");
		rightLeg3 = body.getChild("right_leg_3");
	}

	/** Texture positions match art/dappled.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -1, -2, 3, 2, 5)
				.texOffs(24, 0).addBox(-1.6F, -1.5F, -2.2F, 1, 1, 1)
				.texOffs(24, 0).addBox(0.6F, -1.5F, -2.2F, 1, 1, 1), PartPose.offset(0, 21.8F, -1));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 7).addBox(-1.5F, -0.5F, 0, 3, 1, 4), PartPose.offsetAndRotation(0, 0.1F, 2.8F, -0.05F, 0, 0));
		tail.addOrReplaceChild("fan", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-2.5F, -0.5F, 0, 5, 1, 2), PartPose.offsetAndRotation(0, 0.1F, 3.8F, -0.1F, 0, 0));
		body.addOrReplaceChild("left_feeler", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-0.5F, 0, -5, 1, 0, 5), PartPose.offsetAndRotation(0.6F, -0.4F, -2, -0.35F, -0.45F, 0));
		body.addOrReplaceChild("right_feeler", CubeListBuilder.create().mirror()
				.texOffs(0, 16).addBox(-0.5F, 0, -5, 1, 0, 5), PartPose.offsetAndRotation(-0.6F, -0.4F, -2, -0.35F, 0.45F, 0));
		PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(16, 0).addBox(-0.5F, -0.5F, -3, 1, 1, 3), PartPose.offsetAndRotation(1.4F, 0.4F, -1.2F, 0, -0.65F, 0));
		PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror()
				.texOffs(16, 0).addBox(-0.5F, -0.5F, -3, 1, 1, 3), PartPose.offsetAndRotation(-1.4F, 0.4F, -1.2F, 0, 0.65F, 0));
		leftArm.addOrReplaceChild("left_claw", CubeListBuilder.create()
				.texOffs(16, 4).addBox(-1.5F, -0.5F, -3, 3, 1, 3)
				.texOffs(24, 8).addBox(-1.5F, -0.5F, -5, 1, 1, 2)
				.texOffs(24, 8).addBox(0.5F, -0.5F, -5, 1, 1, 2), PartPose.offsetAndRotation(0, 0, -2.6F, 0, 0.6F, 0));
		rightArm.addOrReplaceChild("right_claw", CubeListBuilder.create().mirror()
				.texOffs(16, 4).addBox(-1.5F, -0.5F, -3, 3, 1, 3)
				.texOffs(24, 8).addBox(-1.5F, -0.5F, -5, 1, 1, 2)
				.texOffs(24, 8).addBox(0.5F, -0.5F, -5, 1, 1, 2), PartPose.offsetAndRotation(0, 0, -2.6F, 0, -0.6F, 0));
		body.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
				.texOffs(14, 15).addBox(0, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(1.2F, 0.5F, -0.2F, 0, 0.35F, 0.45F));
		body.addOrReplaceChild("right_leg_1", CubeListBuilder.create().mirror()
				.texOffs(14, 15).addBox(-3, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(-1.2F, 0.5F, -0.2F, 0, -0.35F, -0.45F));
		body.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
				.texOffs(14, 15).addBox(0, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(1.2F, 0.5F, 1.3F, 0, 0.00F, 0.45F));
		body.addOrReplaceChild("right_leg_2", CubeListBuilder.create().mirror()
				.texOffs(14, 15).addBox(-3, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(-1.2F, 0.5F, 1.3F, 0, 0.00F, -0.45F));
		body.addOrReplaceChild("left_leg_3", CubeListBuilder.create()
				.texOffs(14, 15).addBox(0, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(1.2F, 0.5F, 2.8F, 0, -0.35F, 0.45F));
		body.addOrReplaceChild("right_leg_3", CubeListBuilder.create().mirror()
				.texOffs(14, 15).addBox(-3, 0, -0.5F, 3, 1, 1), PartPose.offsetAndRotation(-1.2F, 0.5F, 2.8F, 0, 0.35F, -0.45F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float step = state.walkAnimationPos * 1.4F;
		ModelPart[] legs = {leftLeg1, rightLeg1, leftLeg2, rightLeg2, leftLeg3, rightLeg3};
		for (int i = 0; i < legs.length; i++) {
			legs[i].yRot += Mth.cos(step + i * 2.1F) * 0.4F * state.walkAnimationSpeed;
		}
		leftFeeler.yRot += Mth.sin(state.ageInTicks * 0.13F) * 0.15F;
		rightFeeler.yRot += Mth.sin(state.ageInTicks * 0.11F) * 0.15F;
		// Claws up and open at whoever comes close.
		float raised = Math.max(shown.threat(), state.bite);
		leftArm.xRot -= 0.8F * raised;
		rightArm.xRot -= 0.8F * raised;
		tail.xRot -= 0.5F * raised;
		// Flees by beating its tail under itself.
		float flick = shown.airborne() * (0.5F + 0.5F * Mth.sin(state.ageInTicks * 1.6F));
		tail.xRot -= 1.4F * flick;
		fan.xRot -= 0.8F * flick;
	}
}
