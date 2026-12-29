package com.vailor.wilds.client.river;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Three saw-toothed ridges on a flat shell, a head too big to pull in, a hooked beak, and a tail like a small crocodile's. */
public class SnappingTurtleModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart lure;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public SnappingTurtleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		lure = jaw.getChild("lure");
		tail = body.getChild("tail");
		tailTip = tail.getChild("tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6, -2, -7, 12, 3, 14)
				.texOffs(0, 17).addBox(-4.5F, -4, -5.5F, 9, 2, 11)
				.texOffs(0, 30).addBox(-5, 1, -6, 10, 1, 12)
				.texOffs(52, 0).addBox(-1, -5.7F, -4.5F, 2, 2, 9)
				.texOffs(52, 0).addBox(2, -5.3F, -4, 2, 2, 9)
				.texOffs(52, 0).addBox(-4, -5.3F, -4, 2, 2, 9), PartPose.offset(0, 20.5F, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(40, 17).addBox(-1.5F, -1.5F, -3, 3, 3, 4)
				// The rest of the neck, inside the shell until it strikes.
				.texOffs(40, 17).addBox(-1.5F, -1.5F, 1, 3, 3, 4)
				.texOffs(54, 17).addBox(-2.5F, -2.5F, -8, 5, 3, 5)
				.texOffs(74, 17).addBox(-1, -1.5F, -9.5F, 2, 3, 2), PartPose.offset(0, -0.5F, -6));
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(54, 25).addBox(-2, 0, -5, 4, 1, 5), PartPose.offset(0, 0.5F, -3));
		jaw.addOrReplaceChild("lure", CubeListBuilder.create()
				.texOffs(82, 17).addBox(-0.5F, -1, -2, 1, 1, 2), PartPose.offset(0, 0, -1.5F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(44, 32).addBox(-1.5F, -1.5F, 0, 3, 2, 6)
				.texOffs(62, 33).addBox(-0.5F, -2.5F, 0, 1, 1, 6), PartPose.offsetAndRotation(0, 0.5F, 6.5F, -0.2F, 0, 0));
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(76, 32).addBox(-1, -1, 0, 2, 1, 6), PartPose.offset(0, 0, 5.5F));
		leg(root, "left_front_leg", 5, -5, false);
		leg(root, "right_front_leg", -5, -5, true);
		leg(root, "left_hind_leg", 5, 5, false);
		leg(root, "right_hind_leg", -5, 5, true);
		return LayerDefinition.create(mesh, 96, 48);
	}

	private static void leg(PartDefinition root, String name, float x, float z, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(76, 0).addBox(right ? -3 : 0, -1, -1.5F, 3, 3, 3)
				.texOffs(76, 6).addBox(right ? -4 : 1, 2, -2.5F, 3, 1, 4, new CubeDeformation(-0.05F)), PartPose.offset(x, 21, z));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		head.yRot += Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD * 0.8F;
		// Mouth agape and still, only the worm on the tongue moves. Then the neck shoots out.
		float gape = Math.max(shown.threat(), state.bite);
		head.xRot -= 0.5F * gape;
		jaw.xRot += 0.95F * gape;
		head.z -= 4 * state.bite;
		lure.visible = gape > 0.05F;
		lure.yRot = Mth.sin(state.ageInTicks * 0.7F) * 0.7F;
		lure.xRot = Mth.sin(state.ageInTicks * 0.43F) * 0.3F;
		// It lowers itself flat to rest.
		body.y += 1.4F * state.rest;
		head.y += 1.3F * state.rest;
		head.z += 1.5F * state.rest;
		float swing = Mth.cos(state.walkAnimationPos * 1.1F) * Math.min(1, state.walkAnimationSpeed * 2);
		float reach = state.isInWater ? 0.9F : 0.65F;
		leftFront.yRot += swing * reach;
		rightFront.yRot += swing * reach;
		leftHind.yRot -= swing * reach;
		rightHind.yRot -= swing * reach;
		body.zRot += 0.05F * swing;
		tail.yRot -= swing * 0.3F;
		tailTip.yRot -= swing * 0.3F;
		tail.yRot += Mth.sin(state.ageInTicks * 0.05F) * 0.08F;
	}
}
