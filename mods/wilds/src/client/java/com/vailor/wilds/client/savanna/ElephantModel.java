package com.vailor.wilds.client.savanna;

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

/** A wall of a body, ears like sails, tusks, and a trunk in three parts that hangs, reaches down or sprays. */
public class ElephantModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart trunk;
	private final ModelPart trunkMiddle;
	private final ModelPart trunkTip;
	private final ModelPart tail;
	private final ModelPart saddle;
	private final ModelPart chests;
	private final ModelPart[] tusks;
	private final ModelPart[] longTusks;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public ElephantModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		trunk = head.getChild("trunk");
		trunkMiddle = trunk.getChild("trunk_middle");
		trunkTip = trunkMiddle.getChild("trunk_tip");
		tail = body.getChild("tail");
		saddle = body.getChild("saddle");
		chests = body.getChild("chests");
		tusks = new ModelPart[] {head.getChild("left_tusk"), head.getChild("right_tusk")};
		longTusks = new ModelPart[] {head.getChild("left_tusk").getChild("curve").getChild("point"),
				head.getChild("right_tusk").getChild("curve").getChild("point")};
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// High at the shoulder, hollow in the back, and falling away behind.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-12, -12, -15, 24, 23, 27)
				.texOffs(44, 84).addBox(-9, 10.5F, -10, 18, 2, 20), PartPose.offset(0, -6, 0));
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(102, 0).addBox(-9, 0, 0, 18, 5, 13), PartPose.offsetAndRotation(0, -14.7F, -14, -0.18F, 0, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(102, 18).addBox(-10, 0, 0, 20, 19, 7), PartPose.offsetAndRotation(0, -12, 10.5F, -0.22F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(164, 0).addBox(-7, -9, -11, 14, 15, 12), PartPose.offset(0, -5, -15.5F));
		head.addOrReplaceChild("crown", CubeListBuilder.create()
				.texOffs(0, 84).addBox(-6, -4, -10, 12, 5, 10), PartPose.offsetAndRotation(0, -8.8F, 0.5F, 0.28F, 0, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(160, 56).addBox(0, 0, 0, 17, 20, 1), PartPose.offsetAndRotation(6.6F, -10, -4, 0, -0.8F, 0.06F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(160, 56).addBox(-17, 0, 0, 17, 20, 1), PartPose.offsetAndRotation(-6.6F, -10, -4, 0, 0.8F, -0.06F));
		PartDefinition trunk = head.addOrReplaceChild("trunk", CubeListBuilder.create()
				.texOffs(216, 0).addBox(-3.5F, -1, -3.5F, 7, 11, 7), PartPose.offsetAndRotation(0, -1, -10, -0.3F, 0, 0));
		PartDefinition middle = trunk.addOrReplaceChild("trunk_middle", CubeListBuilder.create()
				.texOffs(164, 27).addBox(-2.5F, -1, -2.5F, 5, 9, 5), PartPose.offsetAndRotation(0, 10, 0, 0.25F, 0, 0));
		middle.addOrReplaceChild("trunk_tip", CubeListBuilder.create()
				.texOffs(184, 27).addBox(-2, -1, -2, 4, 9, 4), PartPose.offsetAndRotation(0, 8, 0, 0.2F, 0, 0));
		tusk(head, "left_tusk", 5, -0.12F);
		tusk(head, "right_tusk", -5, 0.12F);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(200, 27).addBox(-1, 0, 0, 2, 14, 1)
				.texOffs(206, 27).addBox(-1.5F, 13, 0, 3, 5, 1, new CubeDeformation(0.1F)),
				PartPose.offsetAndRotation(0, -8, 16.3F, 0.05F, 0, 0));
		body.addOrReplaceChild("saddle", CubeListBuilder.create()
				.texOffs(0, 56).addBox(-12.5F, -12.5F, -5, 25, 12, 14)
				.texOffs(78, 56).addBox(-7, -14, -4, 14, 3, 11), PartPose.ZERO);
		body.addOrReplaceChild("chests", CubeListBuilder.create()
				.texOffs(128, 56).addBox(12, -7, -3, 5, 9, 10)
				.texOffs(128, 56).mirror().addBox(-17, -7, -3, 5, 9, 10), PartPose.ZERO);
		CubeListBuilder front = CubeListBuilder.create().texOffs(200, 48).addBox(-4, 0, -4, 8, 16, 8)
				.texOffs(200, 72).addBox(-4.5F, 15, -4.7F, 9, 4, 9);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(200, 48).addBox(-4, 0, -4, 8, 16, 8)
				.texOffs(120, 84).addBox(-4.5F, -3, -4.7F, 9, 11, 9)
				.texOffs(200, 72).addBox(-4.5F, 15, -4.7F, 9, 4, 9);
		legs(root, front, hind, 5, 5, 7.3F, -9.5F, 9.7F);
		return LayerDefinition.create(mesh, 256, 128);
	}

	private static void tusk(PartDefinition head, String name, float x, float outwards) {
		PartDefinition tusk = head.addOrReplaceChild(name, CubeListBuilder.create()
				.texOffs(214, 27).addBox(-1, -1, -7, 2, 2, 7), PartPose.offsetAndRotation(x, 5, -9, 0.75F, outwards, 0));
		tusk.addOrReplaceChild("curve", CubeListBuilder.create()
				.texOffs(214, 36).addBox(-1, -1, -5, 2, 2, 6, new CubeDeformation(-0.15F)),
				PartPose.offsetAndRotation(0, 0, -7, -0.6F, 0, 0))
				.addOrReplaceChild("point", CubeListBuilder.create()
						.texOffs(232, 27).addBox(-0.5F, -0.5F, -6, 1, 1, 6, new CubeDeformation(0.15F)),
						PartPose.offsetAndRotation(0, 0, -4, -0.45F, 0, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		saddle.visible = state.saddled;
		chests.visible = hasChest(state);
		for (ModelPart point : longTusks) {
			point.visible = state.variant == 1;
		}
		for (ModelPart tusk : tusks) {
			tusk.visible = !state.isBaby;
		}
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
		head.yRot += Math.clamp(state.yRot, -35, 35) * Mth.DEG_TO_RAD * 0.8F;
		walk(state, 0.7F, leftFront, rightFront, leftHind, rightHind);

		float flap = Mth.sin(state.ageInTicks * 0.07F) * 0.12F;
		float spread = 0.7F * shown.threat() - flap * (1 - shown.threat());
		leftEar.yRot += spread;
		rightEar.yRot -= spread;
		tail.zRot += Mth.sin(state.ageInTicks * 0.09F) * 0.15F;

		float swing = Mth.sin(state.ageInTicks * 0.05F) * 0.06F + Mth.sin(state.walkAnimationPos * 0.33F) * 0.15F * Math.min(1, state.walkAnimationSpeed);
		trunk.zRot += swing;
		trunkMiddle.zRot += swing;
		trunkTip.zRot += swing * 1.4F;
		// Down to the water, or up and curled over.
		head.y += 5 * shown.low();
		head.xRot += 0.35F * shown.low() - 0.25F * shown.high() + 0.15F * shown.threat() - 0.5F * state.bite;
		trunk.xRot += 0.1F * shown.low() - 1.7F * shown.high() - 0.5F * shown.threat();
		trunkMiddle.xRot += -0.2F * shown.low() - 0.8F * shown.high() - 0.5F * shown.threat();
		trunkTip.xRot += -0.2F * shown.low() - 0.9F * shown.high() - 0.6F * shown.threat();
		lieDown(state.rest, 10, 1.35F, body, leftFront, rightFront, leftHind, rightHind);
		body.y += 7.5F * state.rest;
		// The trunk lies curled on the ground between its forelegs.
		trunk.xRot -= 0.38F * state.rest;
		trunkMiddle.xRot -= 0.35F * state.rest;
		trunkTip.xRot -= 0.7F * state.rest;
	}
}
