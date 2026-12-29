package com.vailor.wilds.client.savanna;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Round-bellied and short-legged beside a horse, with a brush of a mane and a tufted tail. */
public class ZebraModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart saddle;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public ZebraModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		tail = body.getChild("tail");
		saddle = body.getChild("saddle");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Narrow in front, round in the barrel, with a croup that slopes to the tail.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.5F, -5, -10, 9, 10, 10)
				.texOffs(38, 0).addBox(-5, -5, -1, 10, 10, 10)
				.texOffs(0, 20).addBox(-4, 5, -5, 8, 1, 12), PartPose.offset(0, 8, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(78, 0).addBox(-4.5F, 0, 0, 9, 9, 4), PartPose.offsetAndRotation(0, -5, 8, -0.38F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(40, 20).addBox(-2.5F, -12, -3, 5, 12, 6)
				.texOffs(62, 20).addBox(-3, -5, -4, 6, 8, 8)
				.texOffs(104, 0).addBox(-1, -14, 2.3F, 2, 14, 3), PartPose.offsetAndRotation(0, -2.5F, -7.5F, 0.6F, 0, 0));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(90, 17).addBox(-2.5F, -4, -5, 5, 6, 7, new CubeDeformation(0.15F))
				.texOffs(90, 30).addBox(-2, -2.6F, -11, 4, 4, 6)
				.texOffs(114, 0).addBox(-2.8F, -7.5F, 0.5F, 2, 4, 1)
				.texOffs(114, 0).mirror().addBox(0.8F, -7.5F, 0.5F, 2, 4, 1)
				.texOffs(114, 5).mirror(false).addBox(-1, -5.8F, -1.5F, 2, 3, 3), PartPose.offsetAndRotation(0, -10.5F, 0, -0.1F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(114, 12).addBox(-0.5F, 0, 0, 1, 7, 1)
				.texOffs(118, 12).addBox(-1, 6, -0.5F, 2, 6, 2), PartPose.offsetAndRotation(0, -3, 11, 0.25F, 0, 0));
		body.addOrReplaceChild("saddle", CubeListBuilder.create()
				.texOffs(0, 44).addBox(-5, -5, -4.5F, 10, 8, 9, new CubeDeformation(0.45F))
				.texOffs(38, 44).addBox(-3, -7, -5, 6, 2, 2)
				.texOffs(38, 48).addBox(-3.5F, -7, 3, 7, 2, 2), PartPose.ZERO);
		CubeListBuilder front = CubeListBuilder.create().texOffs(60, 40).addBox(-2, 0, -2, 4, 6, 4)
				.texOffs(96, 40).addBox(-1.5F, 6, -1.5F, 3, 4, 3)
				.texOffs(108, 40).addBox(-1.5F, 10, -1.5F, 3, 2, 3, new CubeDeformation(0.2F, 0, 0.2F));
		CubeListBuilder hind = CubeListBuilder.create().texOffs(76, 40).addBox(-2, -1, -3, 4, 7, 6)
				.texOffs(96, 40).addBox(-1.5F, 6, -0.5F, 3, 4, 3)
				.texOffs(108, 40).addBox(-1.5F, 10, -0.5F, 3, 2, 3, new CubeDeformation(0.2F, 0, 0.2F));
		legs(root, front, hind, 12, 12, 2.8F, -7.3F, 7.5F);
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		saddle.visible = state.saddled;
		neck.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F;
		neck.yRot += Math.clamp(state.yRot, -40, 40) * Mth.DEG_TO_RAD * 0.7F;
		walk(state, 1.2F, leftFront, rightFront, leftHind, rightHind);
		neck.xRot += Mth.cos(state.walkAnimationPos * 0.6662F * 2) * 0.05F * state.walkAnimationSpeed;
		tail.zRot += Mth.sin(state.ageInTicks * 0.12F) * 0.2F;
		tail.xRot += 0.5F * Math.min(1, state.walkAnimationSpeed);
		neck.xRot += 0.5F * state.bite;
		lieDown(state.rest, 8, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
		body.y += 1.8F * state.rest;
		leftFront.z += 6 * state.rest;
		rightFront.z += 5 * state.rest;
		leftHind.y -= 0.8F * state.rest;
		rightHind.y -= 0.8F * state.rest;
	}
}
