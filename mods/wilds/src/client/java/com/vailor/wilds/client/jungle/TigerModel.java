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

/** A heavy cat: deep chest, ruff, round ears and a long ringed tail. Creeping, its shoulders stand above its back. */
public class TigerModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public TigerModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		jaw = head.getChild("jaw");
		tail = body.getChild("tail");
		tailTip = tail.getChild("tail_tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -5, -11, 10, 10, 11)
				.texOffs(0, 21).addBox(-4.5F, -4.6F, 0, 9, 8, 12), PartPose.offset(0, 10.5F, 0));
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(92, 0).addBox(-4, 0, 0, 8, 3, 8), PartPose.offsetAndRotation(0, -6.2F, -10.4F, -0.14F, 0, 0));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(44, 0).addBox(-1, -1, 0, 2, 2, 10), PartPose.offsetAndRotation(0, -3, 11.3F, -0.9F, 0, 0));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
				.texOffs(68, 0).addBox(-1, -1, 0, 2, 2, 9), PartPose.offsetAndRotation(0, 0, 9.5F, 0.95F, 0, 0));

		// Carried low, in line with the back.
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(44, 22).addBox(-4.5F, -4, -6, 9, 7, 7)
				.texOffs(76, 22).addBox(-2.5F, -0.6F, -9.5F, 5, 3, 4)
				.texOffs(95, 22).addBox(-4.8F, -6, -3, 3, 3, 1)
				.texOffs(95, 22).mirror().addBox(1.8F, -6, -3, 3, 3, 1).mirror(false)
				.texOffs(76, 36).addBox(-5.5F, -2, -3.4F, 11, 6, 2), PartPose.offset(0, 8.2F, -11));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(76, 30).addBox(-2, 0, -3.6F, 4, 1, 4), PartPose.offset(0, 2.4F, -5.5F));

		CubeListBuilder front = CubeListBuilder.create().texOffs(0, 44).addBox(-2, -2, -2, 4, 11, 4)
				.texOffs(16, 44).addBox(-2.5F, 9, -3.5F, 5, 2, 6);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(38, 44).addBox(-2, -4, -3, 4, 9, 6)
				.texOffs(58, 44).addBox(-1.5F, 5, -1, 3, 4, 3).texOffs(16, 44).addBox(-2.5F, 9, -3, 5, 2, 6);
		root.addOrReplaceChild("left_front_leg", front, PartPose.offset(3.2F, 13, -8));
		root.addOrReplaceChild("right_front_leg", front, PartPose.offset(-3.2F, 13, -8));
		root.addOrReplaceChild("left_hind_leg", hind, PartPose.offset(3, 13, 8.6F));
		root.addOrReplaceChild("right_hind_leg", hind, PartPose.offset(-3, 13, 8.6F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		walk(state, 1, leftFront, rightFront, leftHind, rightHind);
		tail.yRot += Mth.sin(state.ageInTicks * 0.07F) * 0.25F;
		tailTip.yRot += Mth.sin(state.ageInTicks * 0.07F - 1) * 0.4F;
		head.xRot -= 0.35F * state.bite;
		jaw.xRot += 0.9F * state.bite;
		if (isPosing(state)) {
			body.y += 4;
			body.xRot += 0.05F;
			head.y += 7;
			head.z -= 1;
			for (ModelPart front : new ModelPart[] {leftFront, rightFront}) {
				front.y += 3;
				front.xRot = front.xRot * 0.6F - 0.95F;
				front.z += 2;
			}
			for (ModelPart hind : new ModelPart[] {leftHind, rightHind}) {
				hind.y += 3;
				hind.xRot = hind.xRot * 0.6F + 0.85F;
				hind.z -= 1;
			}
			tail.xRot += 0.6F;
			tailTip.yRot += Mth.sin(state.ageInTicks * 0.5F) * 0.5F;
		}
		float lies = state.rest;
		body.y += 8 * lies;
		head.y += 6.5F * lies;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += 8.2F * lies;
			leg.xRot -= 1.5F * lies;
		}
		leftHind.y -= 0.9F * lies;
		rightHind.y -= 0.9F * lies;
		leftHind.yRot -= 0.35F * lies;
		rightHind.yRot += 0.35F * lies;
		tail.xRot += 0.75F * lies;
		tailTip.xRot -= 0.7F * lies;
		tail.yRot += 0.8F * lies;
	}
}
