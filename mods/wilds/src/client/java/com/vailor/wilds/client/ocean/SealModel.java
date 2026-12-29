package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A sausage with a round face. At rest it curls up at both ends like a banana. */
public class SealModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart hips;
	private final ModelPart tail;
	private final ModelPart leftFlipper;
	private final ModelPart rightFlipper;

	public SealModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("neck").getChild("head");
		hips = body.getChild("hips");
		tail = hips.getChild("tail");
		leftFlipper = body.getChild("left_flipper");
		rightFlipper = body.getChild("right_flipper");
	}

	/** Texture positions match art/ocean.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -4, -7, 10, 8, 11)
				.texOffs(42, 0).addBox(-4.5F, -3.4F, 4, 9, 7, 6), PartPose.offset(0, 20, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(72, 0).addBox(-4, -3.6F, -5, 8, 7, 5), PartPose.offsetAndRotation(0, 0, -6, -0.25F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 22).addBox(-3.5F, -4, -6, 7, 6, 6)
				.texOffs(26, 22).addBox(-2, -1, -7.6F, 4, 3, 2), PartPose.offsetAndRotation(0, -1.6F, -3, 0.25F, 0, 0));
		head.addOrReplaceChild("whiskers", CubeListBuilder.create()
				.texOffs(38, 22).addBox(-4, 0, 0, 8, 2, 0), PartPose.offset(0, 0, -7));
		PartDefinition hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(0, 34).addBox(-3.5F, -2.7F, 0, 7, 6, 7), PartPose.offset(0, 0.6F, 9));
		PartDefinition tail = hips.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(32, 34).addBox(-2, -1.5F, 0, 4, 3, 3), PartPose.offset(0, 1, 6.6F));
		tail.addOrReplaceChild("left_foot", CubeListBuilder.create()
				.texOffs(48, 34).addBox(0, -0.5F, 0, 4, 1, 7), PartPose.offsetAndRotation(0, 0, 2, 0, 0.3F, 0));
		tail.addOrReplaceChild("right_foot", CubeListBuilder.create().mirror()
				.texOffs(48, 34).addBox(-4, -0.5F, 0, 4, 1, 7), PartPose.offsetAndRotation(0, 0, 2, 0, -0.3F, 0));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(98, 0).addBox(0, 0, 0, 7, 1, 4), PartPose.offsetAndRotation(4.5F, 2.5F, -5, 0, -0.5F, 0.15F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(98, 0).addBox(-7, 0, 0, 7, 1, 4), PartPose.offsetAndRotation(-4.5F, 2.5F, -5, 0, 0.5F, -0.15F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (state.swimming) {
			sway(state, 0.3F, 0.12F + 0.2F * Math.min(1, state.walkAnimationSpeed), hips, tail);
			leftFlipper.yRot -= 0.5F;
			rightFlipper.yRot += 0.5F;
		} else {
			look(head, state);
			head.xRot -= 0.15F;
			// Humps forward: the front lifts, then the back catches up.
			float hump = Mth.sin(state.walkAnimationPos * 0.9F) * Math.min(1, state.walkAnimationSpeed * 1.4F);
			body.xRot -= 0.18F * Math.max(0, hump);
			hips.xRot += 0.3F * Math.max(0, hump);
			body.y -= Math.max(0, hump);
			leftFlipper.zRot += 0.4F * hump;
			rightFlipper.zRot -= 0.4F * hump;
		}
		head.xRot -= 0.3F * state.rest;
		hips.xRot += 0.3F * state.rest;
		tail.xRot += 0.45F * state.rest;
		leftFlipper.zRot -= (0.25F + 0.2F * Mth.sin(state.ageInTicks * 0.05F)) * state.rest;
		head.xRot -= 0.3F * state.bite;
	}
}
