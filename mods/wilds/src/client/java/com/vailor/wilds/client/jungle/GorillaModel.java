package com.vailor.wilds.client.jungle;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** All chest and arms: it walks on its knuckles with a sloping back, and stands up to beat its chest. */
public class GorillaModel extends PetModel {
	private static final float SLOPE = -0.3F;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftForearm;
	private final ModelPart rightForearm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public GorillaModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		leftArm = body.getChild("left_arm");
		rightArm = body.getChild("right_arm");
		leftForearm = leftArm.getChild("forearm");
		rightForearm = rightArm.getChild("forearm");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -9, -17, 14, 12, 11)
				.texOffs(0, 23).addBox(-6, -7, -6, 12, 10, 9), PartPose.offsetAndRotation(0, 13, 7, SLOPE, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(50, 0).addBox(-4, -6, -5, 8, 9, 7)
				.texOffs(80, 10).addBox(-4, -3.2F, -5.8F, 8, 2, 1)
				.texOffs(106, 0).addBox(-2.5F, -0.6F, -6.8F, 5, 4, 2)
				.texOffs(106, 6).addBox(4, -2, -1, 1, 2, 2)
				.texOffs(106, 6).mirror().addBox(-5, -2, -1, 1, 2, 2),
				PartPose.offsetAndRotation(0, -5, -17, -SLOPE, 0, 0));
		// The crown rises to the back and runs into the heavy neck.
		head.addOrReplaceChild("crown", CubeListBuilder.create()
				.texOffs(80, 0).addBox(-3, 0, 0, 6, 3, 7), PartPose.offsetAndRotation(0, -6.6F, -4.2F, 0.28F, 0, 0));
		body.addOrReplaceChild("nape", CubeListBuilder.create()
				.texOffs(50, 16).addBox(-5, 0, 0, 10, 4, 9), PartPose.offsetAndRotation(0, -10.6F, -16.5F, -0.16F, 0, 0));
		arm(body, "left_arm", 1);
		arm(body, "right_arm", -1);
		leg(root, "left_leg", 3.5F, false);
		leg(root, "right_leg", -3.5F, true);
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static void arm(PartDefinition body, String name, int side) {
		PartDefinition arm = body.addOrReplaceChild(name, CubeListBuilder.create().mirror(side < 0)
				.texOffs(0, 44).addBox(-2.5F, -2, -2.5F, 5, 11, 5), PartPose.offsetAndRotation(8.5F * side, -5, -12, -SLOPE, 0, 0));
		arm.addOrReplaceChild("forearm", CubeListBuilder.create().mirror(side < 0)
				.texOffs(22, 44).addBox(-3, 0, -3, 6, 8, 6)
				.texOffs(48, 44).addBox(-2.5F, 8, -3.5F, 5, 3, 5), PartPose.offset(0, 8, 0));
	}

	private static void leg(PartDefinition root, String name, float x, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(0, 62).addBox(-2.5F, -1, -3, 5, 9, 6)
				.texOffs(24, 62).addBox(-2.5F, 7, -5, 5, 2, 2), PartPose.offset(x, 15, 8));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		if (isPosing(state)) {
			// Up on its hind legs. The arms hang from the body, so they come along.
			body.xRot = -1.35F;
			body.y -= 1;
			head.xRot += 1.05F;
			float drum = state.ageInTicks * 0.9F;
			beat(leftArm, leftForearm, Mth.sin(drum), 1);
			beat(rightArm, rightForearm, Mth.sin(drum + Mth.PI), -1);
			return;
		}
		walk(state, 0.7F, leftArm, rightArm, leftLeg, rightLeg);
		rightArm.xRot -= 1.7F * state.bite;
		rightArm.zRot += 0.4F * state.bite;
		// Sits down, arms in its lap.
		float sits = state.rest;
		body.xRot -= 0.75F * sits;
		body.y += 5.5F * sits;
		head.xRot += 0.75F * sits;
		for (ModelPart arm : new ModelPart[] {leftArm, rightArm}) {
			arm.xRot -= 0.05F * sits;
			arm.y += 2 * sits;
		}
		leftArm.zRot += 0.25F * sits;
		rightArm.zRot -= 0.25F * sits;
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.y += 6 * sits;
			leg.z -= 3 * sits;
			leg.xRot -= 1.4F * sits;
		}
		leftLeg.yRot -= 0.4F * sits;
		rightLeg.yRot += 0.4F * sits;
	}

	/** Elbows out in front, fists swinging in to the chest. */
	private static void beat(ModelPart arm, ModelPart forearm, float drum, int side) {
		arm.y += 3;
		arm.xRot = 0.2F;
		arm.yRot = 0;
		arm.zRot = side * -0.35F;
		forearm.zRot = side * (1.7F + 0.4F * drum);
	}
}
