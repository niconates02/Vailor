package com.vailor.wilds.client.river;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A wide flat head with whiskers, and behind it a body that thins out to nothing. */
public class CatfishModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart middle;
	private final ModelPart tail;
	private final ModelPart leftWhisker;
	private final ModelPart rightWhisker;
	private final ModelPart leftFin;
	private final ModelPart rightFin;

	public CatfishModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		middle = body.getChild("middle");
		tail = middle.getChild("tail");
		leftWhisker = head.getChild("left_whisker");
		rightWhisker = head.getChild("right_whisker");
		leftFin = body.getChild("left_fin");
		rightFin = body.getChild("right_fin");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -2, 4, 4, 5)
				.texOffs(18, 0).addBox(0, -5, -1, 0, 3, 3), PartPose.offset(0, 21.5F, -1));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(24, 0).addBox(-3, -1.5F, -5, 6, 2, 5), PartPose.offset(0, 0.3F, -1.5F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(24, 7).addBox(-2.5F, 0, -4.5F, 5, 1, 5)
				.texOffs(44, 7).addBox(-2, 1, -4.5F, 4, 2, 0), PartPose.offset(0, 0.5F, 0));
		head.addOrReplaceChild("left_whisker", CubeListBuilder.create()
				.texOffs(46, 0).addBox(0, 0, 0, 5, 0, 1), PartPose.offsetAndRotation(2.5F, -0.2F, -4.5F, 0, -0.5F, 0.25F));
		head.addOrReplaceChild("right_whisker", CubeListBuilder.create().mirror()
				.texOffs(46, 0).addBox(-5, 0, 0, 5, 0, 1), PartPose.offsetAndRotation(-2.5F, -0.2F, -4.5F, 0, 0.5F, -0.25F));
		body.addOrReplaceChild("left_fin", CubeListBuilder.create()
				.texOffs(46, 2).addBox(0, 0, 0, 3, 0, 2), PartPose.offsetAndRotation(2, 1.3F, -1, 0, -0.5F, 0.35F));
		body.addOrReplaceChild("right_fin", CubeListBuilder.create().mirror()
				.texOffs(46, 2).addBox(-3, 0, 0, 3, 0, 2), PartPose.offsetAndRotation(-2, 1.3F, -1, 0, 0.5F, -0.35F));
		PartDefinition middle = body.addOrReplaceChild("middle", CubeListBuilder.create()
				.texOffs(0, 13).addBox(-1.5F, -1.5F, 0, 3, 3, 5)
				.texOffs(16, 13).addBox(0, 1.5F, 0, 0, 1, 5), PartPose.offset(0, 0, 2.5F));
		middle.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(28, 13).addBox(-0.5F, -1, 0, 1, 2, 4)
				.texOffs(38, 11).addBox(0, -2.5F, 3.5F, 0, 5, 4), PartPose.offset(0, 0, 4.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		jaw.xRot += 0.7F * state.bite + 0.05F * Mth.sin(state.ageInTicks * 0.12F);
		head.xRot -= 0.25F * state.bite;
		// The whiskers never stop feeling about.
		float feel = Mth.sin(state.ageInTicks * 0.17F) * 0.3F;
		leftWhisker.yRot += feel;
		rightWhisker.yRot += Mth.sin(state.ageInTicks * 0.13F + 2) * 0.3F;
		leftWhisker.zRot += feel * 0.4F;
		leftFin.zRot += Mth.sin(state.ageInTicks * 0.2F) * 0.2F;
		rightFin.zRot -= Mth.sin(state.ageInTicks * 0.2F) * 0.2F;
		if (state.isInWater) {
			sway(state, 0.22F, 0.12F + 0.2F * Math.min(1, state.walkAnimationSpeed), body, middle, tail);
			head.yRot -= body.yRot;
		} else {
			// Stranded, it thrashes.
			body.zRot = Mth.HALF_PI;
			sway(state, 0.9F, 0.35F, middle, tail);
		}
	}
}
