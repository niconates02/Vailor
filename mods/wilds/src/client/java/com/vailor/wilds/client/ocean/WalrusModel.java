package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A mountain of blubber with a moustache and two tusks. */
public class WalrusModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart hips;
	private final ModelPart leftTusk;
	private final ModelPart rightTusk;
	private final ModelPart leftFlipper;
	private final ModelPart rightFlipper;
	private final ModelPart leftFoot;
	private final ModelPart rightFoot;

	public WalrusModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		hips = body.getChild("hips");
		leftTusk = head.getChild("left_tusk");
		rightTusk = head.getChild("right_tusk");
		leftFlipper = body.getChild("left_flipper");
		rightFlipper = body.getChild("right_flipper");
		leftFoot = hips.getChild("left_foot");
		rightFoot = hips.getChild("right_foot");
	}

	/** Texture positions match art/ocean.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-9, -8, -11, 18, 16, 15), PartPose.offset(0, 16, 0));
		// Fat rolls away from the shoulders to the head in front and the small hips behind.
		body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(72, 31).addBox(-7, 0, -4, 14, 12, 6), PartPose.offsetAndRotation(0, -7.2F, -10, 0.14F, 0, 0));
		body.addOrReplaceChild("loins", CubeListBuilder.create()
				.texOffs(66, 0).addBox(-7.5F, 0, 0, 15, 13, 9), PartPose.offsetAndRotation(0, -7.4F, 3, -0.24F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 31).addBox(-5, -5.5F, -8, 10, 9, 9)
				.texOffs(38, 31).addBox(-4.5F, -1.5F, -11.5F, 9, 6, 4), PartPose.offset(0, -5, -12));
		CubeListBuilder tusk = CubeListBuilder.create().texOffs(64, 31).addBox(-1, 0, -1, 2, 10, 2);
		head.addOrReplaceChild("left_tusk", tusk, PartPose.offsetAndRotation(2.4F, 3, -10, -0.12F, 0, -0.06F));
		head.addOrReplaceChild("right_tusk", tusk, PartPose.offsetAndRotation(-2.4F, 3, -10, -0.12F, 0, 0.06F));
		PartDefinition hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(0, 50).addBox(-6, -5, 0, 12, 11, 11), PartPose.offset(0, 2, 9));
		CubeListBuilder foot = CubeListBuilder.create().texOffs(46, 50).addBox(-3, -1, 0, 6, 2, 8);
		hips.addOrReplaceChild("left_foot", foot, PartPose.offsetAndRotation(3.2F, 5, 9, 0, 0.35F, 0));
		hips.addOrReplaceChild("right_foot", foot, PartPose.offsetAndRotation(-3.2F, 5, 9, 0, -0.35F, 0));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(74, 50).addBox(-1, 0, -3, 10, 2, 7), PartPose.offsetAndRotation(8, 4, -6, 0, -0.35F, 0.28F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(74, 50).addBox(-9, 0, -3, 10, 2, 7), PartPose.offsetAndRotation(-8, 4, -6, 0, 0.35F, -0.28F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		leftTusk.visible = rightTusk.visible = !state.isBaby;
		if (state.swimming) {
			sway(state, 0.22F, 0.1F + 0.2F * Math.min(1, state.walkAnimationSpeed), hips);
		} else {
			look(head, state);
			float heave = Mth.sin(state.walkAnimationPos * 0.8F) * Math.min(1, state.walkAnimationSpeed * 1.8F);
			body.xRot -= 0.12F * Math.max(0, heave);
			hips.xRot += 0.2F * Math.max(0, heave);
			leftFlipper.yRot += 0.4F * heave;
			rightFlipper.yRot -= 0.4F * heave;
		}
		head.y += 5 * state.rest;
		// Chin up, so the tusks lie along the ground instead of in it.
		head.xRot -= (0.75F + 0.02F * Mth.sin(state.ageInTicks * 0.06F)) * state.rest;
		body.zRot += 0.1F * state.rest;
		leftFoot.zRot += 0.5F * state.rest;

		float warning = OceanRenderState.in(state, Stance.WARNING);
		body.xRot -= 0.22F * warning;
		hips.xRot += 0.22F * warning;
		head.xRot -= (0.45F + 0.08F * Mth.sin(state.ageInTicks * 0.8F)) * warning;
		head.xRot += 0.45F * state.bite;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("warning", OceanRenderState.posing(Stance.WARNING));
		return poses;
	}
}
