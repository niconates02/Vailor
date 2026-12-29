package com.vailor.wilds.client.forest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A round back, a black mask and a ringed tail. Sits up on its haunches to use its hands. */
public class RaccoonModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public RaccoonModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		tail = body.getChild("tail");
		tailTip = tail.getChild("tail_tip");
		leftArm = root.getChild("left_arm");
		rightArm = root.getChild("right_arm");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Highest over the hips.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -6, -9, 7, 7, 10), PartPose.offsetAndRotation(0, 19.5F, 5, 0.17F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 17).addBox(-1.5F, -1.5F, 0, 3, 3, 6), PartPose.offsetAndRotation(0, -3.5F, 0, -0.75F, 0, 0))
				.addOrReplaceChild("tail_tip", CubeListBuilder.create()
						.texOffs(18, 17).addBox(-2, -2, 0, 4, 4, 6), PartPose.offsetAndRotation(0, 0, 5, 0.55F, 0, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(34, 0).addBox(-3.5F, -3, -5, 7, 5, 5)
				.texOffs(34, 10).addBox(-1.5F, 0, -7, 3, 2, 2)
				.texOffs(44, 10).addBox(-3.5F, -5, -2.5F, 2, 2, 1)
				.texOffs(44, 10).mirror().addBox(1.5F, -5, -2.5F, 2, 2, 1), PartPose.offset(0, 16.5F, -4));
		limb(root, "left_arm", 2, -2.5F, false);
		limb(root, "right_arm", -2, -2.5F, true);
		limb(root, "left_leg", 2, 4, false);
		limb(root, "right_leg", -2, 4, true);
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static void limb(PartDefinition root, String name, float x, float z, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(50, 10).addBox(-1, -1, -1, 2, 6, 2), PartPose.offset(x, 19, z));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		walk(state, 1.2F, leftArm, rightArm, leftLeg, rightLeg);
		tail.yRot += Mth.sin(state.ageInTicks * 0.07F) * 0.2F;
		tailTip.yRot += Mth.sin(state.ageInTicks * 0.07F - 0.9F) * 0.3F;
		boolean washing = isPosing(state);
		float sit = washing || isOnShoulder(state) ? 1 : state.rest;
		body.xRot -= 0.85F * sit;
		body.y += 3.6F * sit;
		body.z -= 1.5F * sit;
		head.y -= 0.8F * sit;
		head.z += 3 * sit;
		for (ModelPart arm : new ModelPart[] {leftArm, rightArm}) {
			arm.z += 2.4F * sit;
			arm.y -= 0.5F * sit;
		}
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.y += 4 * sit;
			leg.z -= 1 * sit;
			leg.xRot -= 1.4F * sit;
		}
		leftLeg.yRot -= 0.35F * sit;
		rightLeg.yRot += 0.35F * sit;
		tail.xRot += 0.95F * sit;
		if (washing) {
			// Both paws rub whatever it is.
			float rub = Mth.sin(state.ageInTicks * 0.9F) * 0.2F;
			leftArm.xRot = -1.15F + rub;
			rightArm.xRot = -1.15F - rub;
			leftArm.yRot = 0.35F;
			rightArm.yRot = -0.35F;
			head.xRot += 0.35F;
		} else if (isCarrying(state)) {
			rightArm.xRot = -0.9F;
			rightArm.yRot = -0.3F;
		} else {
			rightArm.xRot -= 1.3F * state.bite;
		}
	}

	@Override
	public void toHand(PoseStack pose) {
		rightArm.translateAndRotate(pose);
		pose.translate(0.05F, 0.38F, -0.05F);
	}
}
