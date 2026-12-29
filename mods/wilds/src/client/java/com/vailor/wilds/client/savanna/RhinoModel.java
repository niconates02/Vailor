package com.vailor.wilds.client.savanna;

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

/** Low, broad and armoured. The head hangs, so that the horn comes first. */
public class RhinoModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public RhinoModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = body.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// A hump of neck muscle, a sagging belly and a croup that slopes away.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7.5F, -6.5F, -12, 15, 14, 20)
				.texOffs(44, 34).addBox(-8, -6, -13, 16, 13, 8)
				.texOffs(0, 69).addBox(-6, 7, -8, 12, 2, 16), PartPose.offset(0, 6, 0));
		body.addOrReplaceChild("hump", CubeListBuilder.create()
				.texOffs(70, 0).addBox(-6, 0, 0, 12, 6, 13), PartPose.offsetAndRotation(0, -9.6F, -12, -0.24F, 0, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(0, 34).addBox(-7, 0, 0, 14, 13, 8), PartPose.offsetAndRotation(0, -6.5F, 6.5F, -0.32F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(92, 19).addBox(-4, -5, -8, 8, 8, 9)
				.texOffs(92, 36).addBox(-3.5F, -2.5F, -14.5F, 7, 7, 7)
				.texOffs(30, 55).addBox(-1, -7.5F, -8.5F, 2, 4, 3), PartPose.offsetAndRotation(0, 0, -13, 0.42F, 0, 0));
		// Three lengths that thin out and bend back.
		head.addOrReplaceChild("horn", CubeListBuilder.create()
				.texOffs(0, 55).addBox(-1.5F, -4, -2, 3, 4, 4), PartPose.offset(0, -2, -12.3F))
				.addOrReplaceChild("middle", CubeListBuilder.create()
						.texOffs(14, 55).addBox(-1, -5, -1.5F, 2, 5, 3), PartPose.offsetAndRotation(0, -3.6F, 0, -0.25F, 0, 0))
				.addOrReplaceChild("tip", CubeListBuilder.create()
						.texOffs(24, 55).addBox(-0.5F, -4, -1, 1, 4, 2), PartPose.offsetAndRotation(0, -4.6F, 0, -0.3F, 0, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(40, 55).addBox(-1, -4, 0, 2, 4, 1), PartPose.offsetAndRotation(3, -4.5F, 0, -0.2F, 0, 0.35F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(40, 55).addBox(-1, -4, 0, 2, 4, 1), PartPose.offsetAndRotation(-3, -4.5F, 0, -0.2F, 0, -0.35F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(46, 55).addBox(-0.5F, 0, 0, 1, 8, 1)
				.texOffs(50, 55).addBox(-1, 7, -0.5F, 2, 3, 2), PartPose.offsetAndRotation(0, -3.5F, 13.3F, 0.15F, 0, 0));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(58, 55).addBox(-3, -2, -3, 6, 8, 6)
				.texOffs(82, 55).addBox(-2.5F, 5, -2.5F, 5, 5, 5)
				.texOffs(102, 55).addBox(-3, 9, -3.3F, 6, 2, 6);
		legs(root, leg, leg, 13, 13, 4.7F, -8.5F, 9);
		return LayerDefinition.create(mesh, 128, 88);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		head.yRot += Math.clamp(state.yRot, -40, 40) * Mth.DEG_TO_RAD * 0.7F;
		walk(state, 0.8F, leftFront, rightFront, leftHind, rightHind);
		// Ears turn one at a time: it lives by them.
		leftEar.yRot += Mth.sin(state.ageInTicks * 0.06F) * 0.6F;
		rightEar.yRot += Mth.sin(state.ageInTicks * 0.045F + 1) * 0.6F;
		tail.zRot += Mth.sin(state.ageInTicks * 0.1F) * 0.2F;
		tail.xRot += 1.1F * shown.threat();
		head.xRot += 0.3F * shown.threat() - 0.7F * state.bite;
		head.y += 2 * shown.threat();
		// Paws the ground while it makes up its mind.
		float pawing = shown.threat() * Math.max(0, 1 - state.walkAnimationSpeed * 4);
		rightFront.xRot += (0.35F + 0.5F * Mth.sin(state.ageInTicks * 0.55F)) * pawing;
		lieDown(state.rest, 6.2F, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
		body.y += 2.8F * state.rest;
	}
}
