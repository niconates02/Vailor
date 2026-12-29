package com.vailor.wilds.client.river;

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

/** A barrel on short legs, and a square muzzle that opens further than seems possible. */
public class HippoModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public HippoModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = body.getChild("tail");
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
				.texOffs(0, 0).addBox(-9, -8, -12, 18, 16, 22)
				.texOffs(0, 107).addBox(-8, 7, -10, 16, 2, 18), PartPose.offset(0, 9, 2));
		// A barrel: it narrows into the neck and slopes down to the tail.
		body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(0, 84).addBox(-8, 0, -7, 16, 14, 8), PartPose.offsetAndRotation(0, -7.8F, -11.5F, 0.12F, 0, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(48, 84).addBox(-8, 0, 0, 16, 14, 7), PartPose.offsetAndRotation(0, -7.9F, 8.5F, -0.35F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(36, 44).addBox(-5, -5, -8, 10, 8, 10)
				.texOffs(76, 44).addBox(-6.5F, -3, -17, 13, 6, 9)
				.texOffs(92, 0).addBox(2.5F, -4.5F, -16.5F, 3, 2, 3)
				.texOffs(92, 0).mirror().addBox(-5.5F, -4.5F, -16.5F, 3, 2, 3).mirror(false)
				.texOffs(104, 0).addBox(2.5F, -6.5F, -6, 3, 2, 3)
				.texOffs(104, 0).mirror().addBox(-5.5F, -6.5F, -6, 3, 2, 3).mirror(false)
				.texOffs(86, 62).addBox(-5.5F, 2.8F, -16, 11, 1, 3, new CubeDeformation(-0.05F)), PartPose.offset(0, -3.5F, -17));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(0, 62).addBox(-6, 0, -16, 12, 4, 17)
				.texOffs(116, 0).addBox(3.5F, -4, -15, 2, 4, 2)
				.texOffs(116, 0).mirror().addBox(-5.5F, -4, -15, 2, 4, 2).mirror(false)
				.texOffs(92, 9).addBox(-2.5F, -2, -15.5F, 5, 2, 1), PartPose.offset(0, 3, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(104, 9).addBox(-1, -3, 0, 2, 3, 1), PartPose.offsetAndRotation(4, -5, -0.5F, 0, 0, 0.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(104, 9).addBox(-1, -3, 0, 2, 3, 1), PartPose.offsetAndRotation(-4, -5, -0.5F, 0, 0, -0.5F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(110, 9).addBox(-1, 0, 0, 2, 6, 1), PartPose.offsetAndRotation(0, -4, 14.5F, 0.1F, 0, 0));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(58, 62).addBox(-3, 0, -3.5F, 6, 8, 7);
		legs(root, leg, leg, 16, 16, 5.5F, -8, 11);
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		head.yRot += Math.clamp(state.yRot, -40, 40) * Mth.DEG_TO_RAD * 0.8F;
		// The gape: the whole head goes back and the jaw drops, slowly swaying from side to side.
		float gape = Math.max(shown.threat(), state.bite);
		head.xRot -= 0.75F * gape;
		jaw.xRot += 1.3F * gape;
		head.zRot += 0.08F * Mth.sin(state.ageInTicks * 0.12F) * shown.threat();
		float grazing = shown.low();
		head.xRot += 0.75F * grazing;
		head.y += 3.5F * grazing;
		jaw.xRot += 0.12F * grazing * (1 + Mth.sin(state.ageInTicks * 0.35F));
		// Flicks the water out of its ears.
		float flick = Math.max(0, Mth.sin(state.ageInTicks * 0.07F) - 0.85F) * 6 * Mth.sin(state.ageInTicks * 1.6F);
		leftEar.zRot += flick * 0.5F;
		rightEar.zRot -= flick * 0.5F;
		tail.zRot += 0.25F * Mth.sin(state.ageInTicks * 0.1F);
		walk(state, state.isInWater ? 1 : 0.75F, leftFront, rightFront, leftHind, rightHind);
		if (state.isInWater) {
			// Afloat, the face is held up to the air.
			head.y -= 2.5F * (1 - gape);
			head.xRot -= 0.12F * (1 - gape);
		}
		lieDown(state.rest, 3.3F, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
		body.y += 2.5F * state.rest;
	}
}
