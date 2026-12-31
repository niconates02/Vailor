package com.vailor.wilds.client.river;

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

/** The game's own turtle turned mean: its shell with a row of knobs, stout legs for flippers, a head too big to pull in, a hooked beak and a long tail. */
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

	/** The shell, belly and head sit where the game's own turtle has them. Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder shell = CubeListBuilder.create()
				.texOffs(0, 0).addBox(-9.5F, -3, -10, 19, 6, 20)
				.texOffs(0, 27).addBox(-5.5F, 3, -9, 11, 3, 18);
		// One knob on each of the large plates down the middle.
		for (int row = 0; row < 3; row++) {
			shell.texOffs(110, 6).addBox(-1.5F, -4.5F, -8 + 5.5F * row, 3, 2, 4);
		}
		PartDefinition body = root.addOrReplaceChild("body", shell, PartPose.offset(0, 18, 3));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(80, 0).addBox(-4, -3, -8, 8, 5, 7)
				.texOffs(110, 0).addBox(-2, -1, -10, 4, 3, 2)
				// The neck, inside the shell until it strikes.
				.texOffs(60, 27).addBox(-2, -1.5F, -1, 4, 4, 5), PartPose.offset(0, 1.5F, -9));
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(80, 13).addBox(-3, 0, -6, 6, 1, 6), PartPose.offset(0, 2, -2));
		jaw.addOrReplaceChild("lure", CubeListBuilder.create()
				.texOffs(105, 13).addBox(-0.5F, -1, -2, 1, 1, 2), PartPose.offset(0, 0, -2));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(86, 27).addBox(-2, -1.5F, 0, 4, 3, 8)
				.texOffs(111, 14).addBox(-0.5F, -2.5F, 0.5F, 1, 2, 7), PartPose.offsetAndRotation(0, 2.5F, 9, -0.1F, 0, 0));
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(86, 39).addBox(-1, -1, 0, 2, 2, 6), PartPose.offset(0, 0.3F, 7.5F));
		leg(root, "left_front_leg", 60, 37, 7, 5, 6, -3.5F, 0.35F, false);
		leg(root, "right_front_leg", 60, 37, 7, 5, -6, -3.5F, -0.35F, true);
		leg(root, "left_hind_leg", 60, 45, 5, 6, 6, 10, -0.45F, false);
		leg(root, "right_hind_leg", 60, 45, 5, 6, -6, 10, 0.45F, true);
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void leg(PartDefinition root, String name, int u, int v, int length, int width, float x, float z, float turn,
			boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(u, v).addBox(right ? -length : 0, 0, -width / 2F, length, 2, width), PartPose.offsetAndRotation(x, 21.9F, z, 0, turn, 0));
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
		head.z -= 5 * state.bite;
		lure.visible = gape > 0.05F;
		lure.yRot = Mth.sin(state.ageInTicks * 0.7F) * 0.7F;
		lure.xRot = Mth.sin(state.ageInTicks * 0.43F) * 0.3F;
		// It draws its head in to rest, as far as it goes.
		head.z += 4 * state.rest;
		float swing = Mth.cos(state.walkAnimationPos * 1.1F) * Math.min(1, state.walkAnimationSpeed * 2);
		float reach = state.isInWater ? 0.9F : 0.65F;
		leftFront.yRot += swing * reach;
		rightFront.yRot += swing * reach;
		leftHind.yRot -= swing * reach;
		rightHind.yRot -= swing * reach;
		body.zRot += 0.03F * swing;
		tail.yRot -= swing * 0.3F;
		tailTip.yRot -= swing * 0.3F;
		tail.yRot += Mth.sin(state.ageInTicks * 0.05F) * 0.08F;
	}
}
