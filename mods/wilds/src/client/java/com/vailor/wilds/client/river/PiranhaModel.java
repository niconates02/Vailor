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

/** A deep, narrow plate of a fish with a heavy underbite. */
public class PiranhaModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart leftFin;
	private final ModelPart rightFin;

	public PiranhaModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		jaw = body.getChild("jaw");
		tail = body.getChild("tail");
		leftFin = body.getChild("left_fin");
		rightFin = body.getChild("right_fin");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1, -2.5F, -2.5F, 2, 5, 5)
				.texOffs(14, 0).addBox(-1, -2, -4.5F, 2, 2, 2, new CubeDeformation(0.02F))
				.texOffs(22, 0).addBox(0, -4.5F, -1, 0, 2, 4)
				.texOffs(24, 13).addBox(0, 2.5F, -0.5F, 0, 1, 3), PartPose.offset(0, 20.5F, 0));
		body.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(0, 20).addBox(-1, 0, -3, 2, 2, 4, new CubeDeformation(0.15F))
				.texOffs(14, 16).addBox(-1, -1, -2.9F, 2, 1, 2, new CubeDeformation(0.08F)), PartPose.offset(0, 0.2F, -2.4F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 10).addBox(-0.5F, -1, 0, 1, 2, 2)
				.texOffs(6, 10).addBox(0, -2.5F, 1.5F, 0, 5, 3), PartPose.offset(0, 0, 2.3F));
		body.addOrReplaceChild("left_fin", CubeListBuilder.create()
				.texOffs(24, 8).addBox(0, 0, 0, 0, 2, 2), PartPose.offsetAndRotation(1, 0.8F, -1.5F, 0, 0.5F, -0.4F));
		body.addOrReplaceChild("right_fin", CubeListBuilder.create()
				.texOffs(24, 8).addBox(0, 0, 0, 0, 2, 2), PartPose.offsetAndRotation(-1, 0.8F, -1.5F, 0, -0.5F, 0.4F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		jaw.xRot += 0.15F + 0.75F * state.bite;
		leftFin.yRot += Mth.sin(state.ageInTicks * 0.5F) * 0.3F;
		rightFin.yRot -= Mth.sin(state.ageInTicks * 0.5F) * 0.3F;
		if (state.isInWater) {
			sway(state, 0.6F, 0.1F + 0.3F * Math.min(1, state.walkAnimationSpeed), body, tail);
		} else {
			body.zRot = Mth.HALF_PI;
			sway(state, 1.1F, 0.4F, tail);
		}
	}
}
