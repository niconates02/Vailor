package com.vailor.encore.client;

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

/** An illager that all but vanishes in a tall box of a cloak. Only the face looks out, and below it hands and short legs. */
final class IceologerModel extends EntityModel<IceologerRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("iceologer"), "main");

	private final ModelPart cloak;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	IceologerModel(ModelPart root) {
		super(root);
		cloak = root.getChild("cloak");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// It turns and leans about its lower edge. The face is the front of the box, with the hood standing out around it.
		PartDefinition cloak = root.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -21, -5, 16, 21, 12)
				.texOffs(58, 0).addBox(-8, -21, -6.5F, 16, 3, 2)
				.texOffs(58, 5).addBox(-8, -18, -6.5F, 3, 18, 2)
				.texOffs(68, 5).addBox(5, -18, -6.5F, 3, 18, 2), PartPose.offset(0, 15, 0));
		cloak.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(78, 5).addBox(-2, 0, -2.5F, 4, 7, 3), PartPose.offset(0, -13, -5));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 34).addBox(-4, 0, -3, 8, 9, 6), PartPose.offset(0, 11, 0));
		root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(28, 34).addBox(-2, -1, -2, 4, 11, 4)
				.texOffs(44, 34).addBox(-2, 10, -2, 4, 4, 4), PartPose.offset(-6.8F, 5, -1));
		root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(28, 34).mirror().addBox(-2, -1, -2, 4, 11, 4)
				.texOffs(44, 34).mirror().addBox(-2, 10, -2, 4, 4, 4), PartPose.offset(6.8F, 5, -1));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(60, 34).addBox(-2, 0, -2, 4, 5, 4), PartPose.offset(-2.2F, 19, 0));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(60, 34).mirror().addBox(-2, 0, -2, 4, 5, 4), PartPose.offset(2.2F, 19, 0));
		return LayerDefinition.create(mesh, 96, 64);
	}

	@Override
	public void setupAnim(IceologerRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float walk = state.walkAnimationPos * 0.9F;
		float pace = Math.min(1, state.walkAnimationSpeed);
		float raised = state.arms;

		cloak.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5F;
		cloak.xRot = state.xRot * Mth.DEG_TO_RAD * 0.25F - 0.2F * raised + 0.04F * Mth.cos(walk * 2) * pace;
		cloak.zRot = 0.05F * Mth.cos(walk) * pace;
		rightLeg.xRot = Mth.cos(walk) * 1.2F * pace;
		leftLeg.xRot = -Mth.cos(walk) * 1.2F * pace;

		// At rest only the hands show below the cloak. Casting, both hold up something heavy.
		float strain = Mth.sin(age * 0.9F) * 0.05F * raised;
		rightArm.xRot = -0.12F * (1 - raised) - 0.45F * raised + strain - Mth.cos(walk) * 0.4F * pace * (1 - raised);
		leftArm.xRot = -0.12F * (1 - raised) - 0.45F * raised - strain + Mth.cos(walk) * 0.4F * pace * (1 - raised);
		rightArm.zRot = 0.12F + 2.15F * raised;
		leftArm.zRot = -0.12F - 2.15F * raised;
	}
}
