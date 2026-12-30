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

/** A pot of clay: widest at the foot, a broad flat head on top. Its leads are wound around one arm. */
final class ClayGolemModel extends StoutGolemModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("clay_golem"), "main");
	private static final int LEADS = 4;
	private static final float RAISED = -2.2F;

	private final ModelPart[] leads = new ModelPart[LEADS];

	ClayGolemModel(ModelPart root) {
		super(root, root.getChild("body").getChild("head"), new Gait(0.95F, 0.09F, 0.4F, 0.16F));
		for (int i = 0; i < LEADS; i++) {
			leads[i] = leftArm.getChild("lead" + i);
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		pair(root, "leg", CubeListBuilder.create().texOffs(40, 17).addBox(-2, 0, -2.5F, 4, 2, 5), 3, 22, 0);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -7, -5, 14, 7, 10)
				.texOffs(0, 17).addBox(-6, -10, -4, 12, 3, 8), PartPose.offset(0, 22, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(48, 0).addBox(-5.5F, -6, -5, 11, 6, 9)
				.texOffs(58, 17).addBox(-1.5F, -4, -7, 3, 5, 2), PartPose.offset(0, -10, 0));
		pair(body, "arm", CubeListBuilder.create().texOffs(88, 0).addBox(-1.5F, 0, -2.5F, 3, 10, 5), 8.5F, -9, 0.06F);
		PartDefinition arm = body.getChild("left_arm");
		for (int i = 0; i < LEADS; i++) {
			arm.addOrReplaceChild("lead" + i, CubeListBuilder.create().texOffs(68, 17).addBox(-2, 0, -3, 4, 1, 6), PartPose.offsetAndRotation(0, 1 + 1.5F * i, 0, 0, 0, (i % 2 - 0.5F) * 0.14F));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	void pose(GolemRenderState state) {
		// Both arms up at once and down on whoever it is.
		float blow = Mth.sin(state.blow * Mth.PI) * RAISED;
		rightArm.xRot += blow;
		leftArm.xRot += blow;
		for (int i = 0; i < LEADS; i++) {
			leads[i].visible = i < state.load;
		}
	}
}
