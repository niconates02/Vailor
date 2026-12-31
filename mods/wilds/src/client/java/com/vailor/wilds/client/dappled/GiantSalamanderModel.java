package com.vailor.wilds.client.dappled;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The size of a man: a broad flat head with tiny eyes, a body that narrows behind, folds of skin along it and a finned tail. */
public class GiantSalamanderModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart rear;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public GiantSalamanderModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rear = body.getChild("rear");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		tail = rear.getChild("tail");
		tip = tail.getChild("tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/dappled.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -2.5F, -8, 10, 5, 9)
				.texOffs(0, 31).addBox(4.6F, 0, -6.5F, 1, 2, 8)
				.texOffs(0, 31).mirror().addBox(-5.6F, 0, -6.5F, 1, 2, 8).mirror(false), PartPose.offset(0, 20.4F, -2));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(72, 0).addBox(-5.5F, -1.5F, -7, 11, 3, 7)
				.texOffs(72, 10).addBox(-4.5F, -1.4F, -9, 9, 3, 2)
				.texOffs(36, 42).addBox(3.4F, -2.1F, -6, 1, 1, 1)
				.texOffs(36, 42).addBox(-4.4F, -2.1F, -6, 1, 1, 1), PartPose.offset(0, -0.4F, -7.4F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(72, 16).addBox(-4.5F, 0, -8, 9, 1, 8), PartPose.offset(0, 1.5F, -0.6F));
		PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-4, -1.9F, 0, 8, 4, 9)
				.texOffs(18, 31).addBox(3.6F, 0.2F, 0.5F, 1, 1, 7)
				.texOffs(18, 31).mirror().addBox(-4.6F, 0.2F, 0.5F, 1, 1, 7).mirror(false), PartPose.offset(0, 0, 0.6F));
		PartDefinition tail = rear.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 15).addBox(-2, -2, 0, 4, 4, 8), PartPose.offset(0, 0, 8.4F));
		// Flattened from side to side, with a fin above and below.
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(28, 15).addBox(-1, -2.6F, 0, 2, 5, 8), PartPose.offset(0, 0, 7.5F));
		leg(root, "left_front_leg", 4.4F, -7.5F, 0.3F, false);
		leg(root, "right_front_leg", -4.4F, -7.5F, -0.3F, true);
		leg(root, "left_hind_leg", 3.6F, 4.6F, -0.4F, false);
		leg(root, "right_hind_leg", -3.6F, 4.6F, 0.4F, true);
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void leg(PartDefinition root, String name, float x, float z, float turn, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(36, 31).addBox(right ? -4 : 0, -0.4F, -1.5F, 4, 2, 3)
				.texOffs(36, 37).addBox(right ? -5 : 2, 1.4F, -2, 3, 1, 3), PartPose.offsetAndRotation(x, 21.6F, z, 0, turn, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		// One bend runs from the head to the end of the tail, slow on the ground, quicker in the water.
		boolean swims = state.isInWater;
		float at = swims ? state.ageInTicks * 0.2F + state.walkAnimationPos * 0.3F : state.walkAnimationPos * 0.6F;
		float reach = swims ? 0.08F + 0.35F * Math.min(1, state.walkAnimationSpeed) : 0.3F * Math.min(1, state.walkAnimationSpeed * 1.5F);
		body.yRot += Mth.sin(at) * 0.3F * reach;
		rear.yRot += Mth.sin(at - 0.9F) * 0.6F * reach;
		tail.yRot += Mth.sin(at - 1.8F) * 1.1F * reach;
		tip.yRot += Mth.sin(at - 2.7F) * 1.4F * reach;
		head.yRot += Math.clamp(state.yRot, -35, 35) * Mth.DEG_TO_RAD * 0.6F - Mth.sin(at) * 0.3F * reach;
		float step = Mth.cos(at) * (swims ? 0.2F : 0.6F) * Math.min(1, state.walkAnimationSpeed * 1.5F);
		leftFront.yRot += step;
		rightFront.yRot += step;
		leftHind.yRot -= step;
		rightHind.yRot -= step;
		float gape = Math.max(state.bite, shown.threat());
		head.xRot -= 0.3F * gape;
		jaw.xRot += 0.65F * gape;
		// Flat on the bottom, tail curled round.
		body.y += 0.8F * state.rest;
		tail.yRot += 0.45F * state.rest;
		tip.yRot += 0.6F * state.rest;
	}
}
