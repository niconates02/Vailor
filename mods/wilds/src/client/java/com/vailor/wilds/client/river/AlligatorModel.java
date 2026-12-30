package com.vailor.wilds.client.river;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Low and long: a flat skull, a hinged jaw, sprawling legs and a tail in three parts. */
public class AlligatorModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailMiddle;
	private final ModelPart tailTip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public AlligatorModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		tail = body.getChild("tail");
		tailMiddle = tail.getChild("tail_middle");
		tailTip = tailMiddle.getChild("tail_tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation proud = new CubeDeformation(0.05F);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6, -3, -10, 12, 7, 20)
				.texOffs(0, 27).addBox(-4, -4, -9, 2, 1, 18)
				.texOffs(0, 27).addBox(2, -4, -9, 2, 1, 18), PartPose.offset(0, 19, 0));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(64, 0).addBox(-4, -3, -7, 8, 5, 7)
				.texOffs(64, 12).addBox(-3, -1, -18, 6, 2, 11)
				.texOffs(94, 0).addBox(-2, -2, -18, 4, 1, 2)
				.texOffs(106, 0).addBox(-4, -5, -6, 2, 2, 2)
				.texOffs(106, 0).mirror().addBox(2, -5, -6, 2, 2, 2).mirror(false)
				.texOffs(64, 25).addBox(-3, 1, -18, 6, 1, 11, proud), PartPose.offset(0, 0, -10));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(0, 46).addBox(-3, 0, -16, 6, 2, 16)
				.texOffs(64, 37).addBox(-3, -1, -16, 6, 1, 11, new CubeDeformation(-0.1F)), PartPose.offset(0, 1.5F, -1));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 64).addBox(-4, 0, 0, 8, 6, 12)
				.texOffs(40, 64).addBox(-3, -2, 0, 0, 2, 12)
				.texOffs(40, 64).addBox(3, -2, 0, 0, 2, 12), PartPose.offset(0, -2.5F, 10));
		PartDefinition middle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
				.texOffs(64, 50).addBox(-2.5F, 0, 0, 5, 5, 12)
				.texOffs(40, 64).addBox(-2, -2, 0, 0, 2, 12)
				.texOffs(40, 64).addBox(2, -2, 0, 0, 2, 12), PartPose.offset(0, 0.5F, 12));
		middle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
				.texOffs(98, 50).addBox(-1, 0, 0, 2, 4, 13)
				.texOffs(98, 67).addBox(0, -3, 0, 0, 3, 13), PartPose.offset(0, 0.5F, 12));

		leg(root, "left_front_leg", 5.5F, -7, false);
		leg(root, "right_front_leg", -5.5F, -7, true);
		leg(root, "left_hind_leg", 5.5F, 7, false);
		leg(root, "right_hind_leg", -5.5F, 7, true);
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static void leg(PartDefinition root, String name, float x, float z, boolean right) {
		CubeListBuilder cubes = CubeListBuilder.create().mirror(right)
				.texOffs(0, 82).addBox(right ? -5 : 0, -1, -2, 5, 3, 4)
				.texOffs(38, 82).addBox(right ? -5 : 2, 1, -2, 3, 3, 4)
				.texOffs(18, 82).addBox(right ? -6 : 2, 4, -4, 4, 1, 6);
		root.addOrReplaceChild(name, cubes, PartPose.offset(x, 19, z));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		body.y += 0.9F * state.rest;
		head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.6F;
		// Basks with its mouth open. The lower jaw stays level, so the skull does most of the opening.
		float gape = (0.42F + 0.03F * Mth.sin(state.ageInTicks * 0.05F)) * state.rest
				+ 0.95F * state.bite + (state.holding ? 0.4F : 0);
		head.xRot -= gape * 0.9F;
		jaw.xRot += gape;

		if (state.isInWater && state.rest == 0) {
			// The nostrils stay out, just.
			head.xRot -= 0.1F;
			// Legs trail; the tail does the work.
			for (ModelPart leg : new ModelPart[] {leftFront, leftHind}) {
				leg.yRot -= 1.1F;
			}
			for (ModelPart leg : new ModelPart[] {rightFront, rightHind}) {
				leg.yRot += 1.1F;
			}
			sway(state, 0.15F + (state.holding ? 0.3F : 0), 0.16F + 0.2F * Math.min(1, state.walkAnimationSpeed), tail, tailMiddle, tailTip);
		} else {
			// Sprawling legs swing forwards and back, not up and down.
			float swing = Mth.cos(state.walkAnimationPos) * 0.9F * Math.min(1, state.walkAnimationSpeed * 1.5F);
			leftFront.yRot += swing;
			rightFront.yRot += swing;
			leftHind.yRot -= swing;
			rightHind.yRot -= swing;
			body.yRot += swing * 0.08F;
			tail.yRot -= swing * 0.25F;
			tailMiddle.yRot -= swing * 0.3F;
			tailTip.yRot -= swing * 0.35F;
			tail.xRot -= 0.1F * (1 - state.rest);
			tailMiddle.xRot -= 0.06F * (1 - state.rest);
			tailMiddle.yRot += 0.35F * state.rest;
			tailTip.yRot += 0.4F * state.rest;
		}
	}
}
