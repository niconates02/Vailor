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

/** One bale of hay with a face, sticks for arms and straw standing up on it. What it gathers hangs on its back in a sack. */
final class HayGolemModel extends StoutGolemModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("hay_golem"), "main");
	private static final int LOADS = 3;
	private static final float BOWS = 0.28F;
	private static final float REACHES = -0.9F;

	private final ModelPart[] loads = new ModelPart[LOADS];

	HayGolemModel(ModelPart root) {
		super(root, root.getChild("body"), new Gait(1.25F, 0.07F, 0.8F, 0.1F));
		for (int i = 0; i < LOADS; i++) {
			loads[i] = body.getChild("load" + (i + 1));
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		pair(root, "leg", CubeListBuilder.create().texOffs(18, 22).addBox(-1.5F, 0, -2, 3, 2, 4), 3, 22, 0);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6, -12, -5, 12, 12, 10)
				.texOffs(106, 0).addBox(-1.5F, -9, -7, 3, 5, 2), PartPose.offset(0, 22, 0));
		cross(body, "tuft", CubeListBuilder.create().texOffs(32, 22).addBox(-4.5F, -4, 0, 9, 4, 0), 0, -12, 0);
		pair(body, "arm", CubeListBuilder.create().texOffs(74, 0).addBox(-1, 0, -1, 2, 9, 2), 7, -9, 0.18F);
		body.addOrReplaceChild("load1", CubeListBuilder.create().texOffs(0, 22).addBox(-3, -8, 5, 6, 4, 3), PartPose.ZERO);
		body.addOrReplaceChild("load2", CubeListBuilder.create().texOffs(82, 0).addBox(-4, -9, 5, 8, 6, 4), PartPose.ZERO);
		body.addOrReplaceChild("load3", CubeListBuilder.create().texOffs(44, 0).addBox(-5, -10, 5, 10, 8, 5), PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	void pose(GolemRenderState state) {
		// It bows to the plant and picks with both sticks.
		float picking = Mth.sin(state.ageInTicks * 0.5F) * 0.2F;
		body.xRot += BOWS * state.working;
		rightArm.xRot += (REACHES + picking) * state.working;
		leftArm.xRot += (REACHES - picking) * state.working;
		for (int i = 0; i < LOADS; i++) {
			loads[i].visible = state.load == i + 1;
		}
	}
}
