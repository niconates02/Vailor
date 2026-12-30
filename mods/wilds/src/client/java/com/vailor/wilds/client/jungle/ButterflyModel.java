package com.vailor.wilds.client.jungle;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Two pairs of flat wings on a thread of a body. */
public class ButterflyModel extends PetModel {
	private final ModelPart all;
	private final ModelPart left;
	private final ModelPart right;

	public ButterflyModel(ModelPart root) {
		super(root);
		all = root.getChild("all");
		left = all.getChild("left_wings");
		right = all.getChild("right_wings");
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition all = root.addOrReplaceChild("all", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-0.5F, -1, -2.5F, 1, 1, 5), PartPose.offset(0, 23.5F, 0));
		feeler(all, "left_feeler", 1);
		feeler(all, "right_feeler", -1);
		wings(all, "left_wings", 1);
		wings(all, "right_wings", -1);
		return LayerDefinition.create(mesh, 32, 32);
	}

	/** A thin rod from the head, forward, up and outward. */
	private static void feeler(PartDefinition all, String name, int side) {
		all.addOrReplaceChild(name, CubeListBuilder.create()
				.texOffs(12, 0).addBox(-0.5F, -0.5F, -2.8F, 1, 1, 3, new CubeDeformation(-0.36F)),
				PartPose.offsetAndRotation(0.25F * side, -0.8F, -2.2F, -0.55F, -0.4F * side, 0));
	}

	private static void wings(PartDefinition all, String name, int side) {
		all.addOrReplaceChild(name, CubeListBuilder.create().mirror(side < 0)
				.texOffs(0, 8).addBox(side > 0 ? 0 : -6, 0, -4, 6, 0, 9), PartPose.offset(0.3F * side, -1, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		// Quick beats in the air. On a flower the wings open and close slowly, mostly shut.
		float flying = 0.35F + 1.05F * Mth.sin(state.ageInTicks * 1.1F);
		float sitting = 0.9F + 0.5F * Mth.sin(state.ageInTicks * 0.09F);
		float open = Mth.lerp(state.rest, flying, sitting);
		left.zRot = -open;
		right.zRot = open;
		all.xRot = -0.35F * (1 - state.rest);
		all.y -= 1.5F * (1 - state.rest);
	}
}
