package com.vailor.wilds.client.dryland;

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

/**
 * The desert bighorn: a shorn sheep with the shoulders of a goat. Look 0 is a ram with horns in a full curl, look 1 a ewe
 * with short ones; the young have none. Gestures: low grazes, threat lowers the horns to clash, high rears up before it.
 */
public class BighornModel extends GestureModel {
	public static final int RAM = 0;
	public static final int EWE = 1;

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart[] curls;
	private final ModelPart[] spikes;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public BighornModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		curls = new ModelPart[] {head.getChild("left_curl"), head.getChild("right_curl")};
		spikes = new ModelPart[] {head.getChild("left_spike"), head.getChild("right_spike")};
		leftFront = body.getChild("left_front_leg");
		rightFront = body.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match bighorn() in art/dry_land.py. The body turns about the hips and takes the front legs with it. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -5, -15, 10, 10, 9)
				.texOffs(40, 0).addBox(-4.5F, -4.6F, -6.1F, 9, 9, 10), PartPose.offset(0, 10, 5));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(80, 0).addBox(-3, -7, -3, 6, 9, 6, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, -1.5F, -13, 0.65F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 20).addBox(-3, -4, -4, 6, 6, 6)
				.texOffs(24, 20).addBox(-2, -1.1F, -7.5F, 4, 3, 4), PartPose.offsetAndRotation(0, -6.5F, 0, -0.45F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(40, 20).mirror(side < 0)
					.addBox(side > 0 ? 0 : -3, -1, -0.5F, 3, 2, 1), PartPose.offsetAndRotation(side * 2.6F, -0.3F, 0.3F, 0, -side * 0.35F, side * 0.25F));
			curl(head.addOrReplaceChild(name + "curl", CubeListBuilder.create(), PartPose.offset(0, 0.3F, 1)), side);
			PartDefinition spike = head.addOrReplaceChild(name + "spike", CubeListBuilder.create().texOffs(80, 50).mirror(side < 0)
					.addBox(-1, -1, -0.5F, 2, 2, 4), PartPose.offsetAndRotation(side * 1.7F, -3.8F, -0.5F, 0.6F, side * 0.2F, 0));
			spike.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(92, 50).mirror(side < 0)
					.addBox(-0.5F, -0.5F, 0, 1, 1, 3), PartPose.offsetAndRotation(0, 0, 3.2F, -0.35F, 0, 0));
			body.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().texOffs(0, 34).mirror(side < 0)
					.addBox(-1.5F, 0, -1.5F, 3, 10, 3), PartPose.offset(side * 2.9F, 4, -12.5F));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().texOffs(12, 34).mirror(side < 0)
					.addBox(-1.5F, 0, -1.5F, 3, 10, 3), PartPose.offset(side * 2.7F, 14, 6.8F));
		}
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(26, 34).addBox(-1, 0, -1, 2, 4, 2), PartPose.offsetAndRotation(0, -3.8F, 4, 0.25F, 0, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	/**
	 * Six boxes in a spiral against the side of the head: from the side of the crown back, down behind the ear and forward past
	 * the cheek to the tip. They reach into each other at the corners, and each lies in planes of its own.
	 */
	private static void curl(PartDefinition ring, int side) {
		int[][] boxes = {{0, 50, 3, 4, 6}, {18, 50, 3, 4, 6}, {36, 50, 3, 3, 5}, {54, 50, 2, 3, 5}, {0, 62, 2, 2, 5}, {16, 62, 1, 1, 4}};
		float[] out = {3.2F, 4, 4.7F, 4.3F, 4.45F, 4.6F};
		for (int i = 0; i < boxes.length; i++) {
			int[] b = boxes[i];
			float turn = (78 - 49 * i) * Mth.DEG_TO_RAD;
			float radius = 3.8F - 0.05F * i;
			ring.addOrReplaceChild("piece_" + i, CubeListBuilder.create().texOffs(b[0], b[1]).mirror(side < 0)
							.addBox(-b[2] / 2F, -b[3] / 2F, -b[4] / 2F, b[2], b[3], b[4]),
					PartPose.offsetAndRotation(side * out[i], -radius * Mth.sin(turn), radius * Mth.cos(turn), turn - Mth.HALF_PI, 0, 0));
		}
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		for (ModelPart curl : curls) {
			curl.visible = state.variant == RAM && !state.isBaby;
		}
		for (ModelPart spike : spikes) {
			spike.visible = state.variant == EWE && !state.isBaby;
		}
		if (state.isBaby) {
			head.xScale = head.yScale = head.zScale = 1.3F;
		} else if (state.variant == EWE) {
			neck.xScale = neck.zScale = 0.9F;
			head.xScale = 1.05F;
		}
		look(head, state);
		walk(state, 0.9F, leftFront, rightFront, leftHind, rightHind);
		graze(shown.low(), state.ageInTicks);
		lowerHorns(shown.threat());
		rear(shown.high());
		lie(state.rest);
		head.xRot += 0.3F * state.bite;
	}

	private void graze(float much, float age) {
		neck.xRot += 1.55F * much;
		neck.y += 4.5F * much;
		neck.z -= 2 * much;
		head.xRot += (-0.55F + 0.06F * Mth.sin(age * 0.6F)) * much;
	}

	/** The neck level with the back and the nose tucked in, so that the horns come first. */
	private void lowerHorns(float much) {
		neck.xRot += 0.75F * much;
		head.xRot += 0.35F * much;
	}

	/** Up on the hind legs with the front ones folded, chin on its chest. */
	private void rear(float much) {
		body.xRot -= 0.85F * much;
		body.y += 1.2F * much;
		neck.xRot += 0.5F * much;
		head.xRot += 0.65F * much;
		leftFront.xRot -= 0.35F * much;
		rightFront.xRot -= 0.8F * much;
		// The hips swing forward under the weight.
		leftHind.z -= 3.4F * much;
		rightHind.z -= 3.4F * much;
		leftHind.xRot += 0.12F * much;
		rightHind.xRot -= 0.12F * much;
	}

	private void lie(float much) {
		body.y += 8.8F * much;
		leftHind.y += 8.5F * much;
		rightHind.y += 8.5F * much;
		leftFront.y -= 0.3F * much;
		rightFront.y -= 0.3F * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.xRot = Mth.lerp(much, leg.xRot, -Mth.HALF_PI);
			leg.yScale = 1 - 0.35F * much;
		}
		leftHind.x += 1.6F * much;
		rightHind.x -= 1.6F * much;
	}
}
