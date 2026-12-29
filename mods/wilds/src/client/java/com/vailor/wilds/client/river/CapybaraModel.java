package com.vailor.wilds.client.river;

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

/** A tailless loaf with a tall, blunt box of a head held level, as if nothing had ever surprised it. */
public class CapybaraModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public CapybaraModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -4, -7, 10, 9, 12), PartPose.offset(0, 14.5F, 0));
		// The back rises to the hips and rounds off to end above the hind feet: it has no tail.
		body.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(50, 25).addBox(-4.5F, 0, -8, 9, 4, 8), PartPose.offsetAndRotation(0, -5, 4, 0.12F, 0, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(0, 24).addBox(-4.5F, 0, 0, 9, 8, 2), PartPose.offset(0, -3.4F, 5));
		body.addOrReplaceChild("croup", CubeListBuilder.create()
				.texOffs(0, 36).addBox(-4, 0, 0, 8, 3, 3), PartPose.offsetAndRotation(0, -5, 4, -0.55F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(50, 0).addBox(-3, -5, -8, 6, 7, 9)
				.texOffs(50, 16).addBox(-3.5F, -4, -9, 7, 6, 3), PartPose.offset(0, -1.5F, -6.5F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(70, 16).addBox(-1, -2, -0.5F, 2, 2, 1), PartPose.offsetAndRotation(2.6F, -4.1F, -0.3F, 0, 0, 0.7F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(70, 16).addBox(-1, -2, -0.5F, 2, 2, 1), PartPose.offsetAndRotation(-2.6F, -4.1F, -0.3F, 0, 0, -0.7F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(34, 24).addBox(-1.5F, 0, -1.5F, 3, 5, 3)
				.texOffs(46, 25).addBox(-1.5F, 4, -2.5F, 3, 1, 1);
		legs(root, leg, leg, 19, 19, 3.2F, -4.5F, 5.5F);
		return LayerDefinition.create(mesh, 96, 48);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		head.yRot += Math.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F + 0.85F * shown.low();
		head.y += 3 * shown.low() - 1.5F * (state.isInWater ? 1 : 0);
		// One ear twitches. That is all the excitement there is.
		leftEar.zRot += Math.max(0, Mth.sin(state.ageInTicks * 0.09F) - 0.9F) * 5 * Mth.sin(state.ageInTicks * 1.4F);
		rightEar.zRot -= Math.max(0, Mth.sin(state.ageInTicks * 0.06F) - 0.92F) * 5 * Mth.sin(state.ageInTicks * 1.4F);
		walk(state, 0.9F, leftFront, rightFront, leftHind, rightHind);
		head.y += Mth.sin(state.ageInTicks * 0.07F) * 0.25F * state.rest;
		lieDown(state.rest, 3, 1.45F, body, leftFront, rightFront, leftHind, rightHind);
		// Chin on the ground.
		body.y += 1.4F * state.rest;
		head.y += 3.4F * state.rest;
	}
}
