package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Small and bent, its head pushed forward under a patched hood, below a pack as big as itself. */
final class RascalModel extends EntityModel<RascalRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("rascal"), "main");
	private static final float HAND = 6;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart pack;

	RascalModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
		pack = body.getChild("pack");
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 34).addBox(-4, -8, -3, 8, 8, 6)
				.texOffs(0, 48).addBox(-4.5F, -3, -3.5F, 9, 5, 7)
				.texOffs(32, 48).addBox(-3.5F, 0, -2.5F, 7, 3, 5), PartPose.offset(0, 18, 0.5F));
		body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -5, -8, 9, 8, 8)
				// The hood stands out over the brow.
				.texOffs(0, 16).addBox(-5, -6, -9, 10, 4, 9)
				.texOffs(38, 16).addBox(-5, -2, -4, 10, 5, 4), PartPose.offset(0, -6.5F, 0.5F));
		body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(38, 0).addBox(-2, -1, -1.5F, 3, 6, 3)
				.texOffs(50, 0).addBox(-2.5F, 4, -2, 4, 4, 4), PartPose.offset(-4.5F, -5.5F, -0.5F));
		body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(38, 0).mirror().addBox(-1, -1, -1.5F, 3, 6, 3)
				.texOffs(50, 0).addBox(-1.5F, 4, -2, 4, 4, 4), PartPose.offset(4.5F, -5.5F, -0.5F));
		body.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(66, 0).addBox(-5.5F, -9, 0, 11, 11, 7)
				.texOffs(66, 18).addBox(-4, -6, 7, 8, 7, 3)
				.texOffs(66, 28).addBox(-7, -13, 0.5F, 14, 4, 4), PartPose.offset(0, 0.5F, 2.8F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(38, 9).addBox(-1.5F, 0, -2, 3, 4, 3), PartPose.offset(-2, 20, 0.5F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(38, 9).mirror().addBox(-1.5F, 0, -2, 3, 4, 3), PartPose.offset(2, 20, 0.5F));
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** To its right hand, but upright and facing the way it faces, whatever the arm does. */
	void toHand(PoseStack pose) {
		root.translateAndRotate(pose);
		body.translateAndRotate(pose);
		pose.translate(rightArm.x / 16, rightArm.y / 16, rightArm.z / 16);
		pose.translate(-Mth.sin(rightArm.zRot) * HAND / 16, Mth.cos(rightArm.zRot) * HAND / 16, -2.2F / 16);
		pose.rotateDegrees(Axis.XP, 180 - body.xRot * Mth.RAD_TO_DEG);
	}

	@Override
	public void setupAnim(RascalRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float walk = state.walkAnimationPos * 1.1F;
		float pace = Math.min(1, state.walkAnimationSpeed);
		float crouch = state.crouch;
		pack.visible = state.hasPresent;

		float stoop = 0.3F + 0.15F * pace;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * (0.8F - 0.4F * crouch);
		head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.8F - stoop + 0.03F * Mth.sin(age * 0.09F);
		rightLeg.xRot = Mth.cos(walk) * 1.2F * pace;
		leftLeg.xRot = -Mth.cos(walk) * 1.2F * pace;
		rightArm.xRot = -Mth.cos(walk) * pace - stoop - 0.25F;
		leftArm.xRot = Mth.cos(walk) * pace - stoop - 0.25F;
		body.xRot = stoop;
		body.y -= Math.abs(Mth.sin(walk)) * pace;
		pack.xRot = -0.12F + Mth.cos(walk * 2) * 0.06F * pace;

		// Knees up, hands over its eyes, with a peek between the fingers now and then.
		float peek = Math.max(0, Mth.sin(age * 0.045F)) * crouch;
		body.y += 2.2F * crouch - 1.2F * peek;
		body.xRot += 0.1F * crouch;
		head.xRot += (0.15F - 0.3F * peek) * crouch;
		rightLeg.xRot -= 1.3F * crouch;
		leftLeg.xRot -= 1.3F * crouch;
		rightLeg.y += 2 * crouch;
		leftLeg.y += 2 * crouch;
		rightArm.xRot += (-1.25F + 0.8F * peek) * crouch;
		leftArm.xRot += (-1.25F + 0.8F * peek) * crouch;
		rightArm.z -= 5 * crouch;
		leftArm.z -= 5 * crouch;
		rightArm.yRot = -0.45F * crouch;
		leftArm.yRot = 0.45F * crouch;

		if (state.tells) {
			// Hopping from one foot to the other, and holding out what there is to win.
			float hop = Math.abs(Mth.sin(age * 0.45F));
			root.y -= 2.5F * hop;
			rightArm.xRot = 0;
			rightArm.zRot = 1.75F + 0.1F * Mth.sin(age * 0.9F);
			leftArm.xRot = -0.3F;
			leftArm.zRot = -1.1F + 0.35F * Mth.sin(age * 0.45F);
			rightLeg.xRot = -0.5F * hop;
			leftLeg.xRot = 0.4F * hop;
		}
	}
}
