package com.vailor.stonewake.client;

import com.vailor.stonewake.StonewakeMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Two old stones, the upper one a little askew, with moss over brow, back and one shoulder and a flower on top. */
final class MossyGolemModel extends StoutGolemModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("mossy_golem"), "main");
	private static final float HANDS_OUT = -1.2F;

	MossyGolemModel(ModelPart root) {
		super(root, root.getChild("body").getChild("head"), new Gait(1.1F, 0.08F, 0.5F, 0.2F));
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		pair(root, "leg", CubeListBuilder.create().texOffs(50, 16).addBox(-2, 0, -2, 4, 3, 4), 2.8F, 21, 0);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(40, 0).addBox(-6, -5, -4, 12, 5, 8), PartPose.offset(0, 21, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5.5F, -7, -5, 11, 7, 9)
				.texOffs(66, 16).addBox(-1.5F, -5, -7, 3, 5, 2)
				.texOffs(80, 0).addBox(-6, -8, -5.5F, 12, 3, 10)
				.texOffs(28, 16).addBox(-6, -7, 3.6F, 10, 8, 1), PartPose.offset(1, -5, 0));
		cross(head, "flower", CubeListBuilder.create().texOffs(76, 16).addBox(-2.5F, -5, 0, 5, 5, 0), -3, -8, 1);
		body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0, -2, 3, 8, 4), PartPose.offset(-7.5F, -6, 0));
		body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(14, 16).addBox(-1.5F, 0, -2, 3, 8, 4), PartPose.offset(7.5F, -6, 0));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	void pose(GolemRenderState state) {
		// Its hands go up and down a little over whoever it heals.
		float out = HANDS_OUT + 0.08F * Mth.sin(state.ageInTicks * 0.15F);
		rightArm.xRot = Mth.lerp(state.working, rightArm.xRot, out);
		leftArm.xRot = Mth.lerp(state.working, leftArm.xRot, out);
		head.xRot += 0.1F * state.working;
	}
}
