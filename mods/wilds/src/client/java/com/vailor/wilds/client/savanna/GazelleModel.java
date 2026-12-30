package com.vailor.wilds.client.savanna;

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

/** Slight, on thin legs. Bucks carry long ringed horns, does short ones and fawns none. */
public class GazelleModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftHorn;
	private final ModelPart rightHorn;
	private final ModelPart tail;
	private final ModelPart leftEar;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public GazelleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		leftHorn = head.getChild("left_horn");
		rightHorn = head.getChild("right_horn");
		leftEar = head.getChild("left_ear");
		tail = body.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -4, -7, 6, 7, 7)
				.texOffs(26, 0).addBox(-2.5F, -4, 0, 5, 6, 8), PartPose.offset(0, 10, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(52, 0).addBox(-1.5F, -8, -2, 3, 10, 4), PartPose.offsetAndRotation(0, -1.5F, -5.5F, 0.4F, 0, 0));
		neck.addOrReplaceChild("base", CubeListBuilder.create()
				.texOffs(52, 14).addBox(-2, -3, -1, 4, 5, 4), PartPose.rotation(0.5F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(66, 0).addBox(-2, -3.5F, -3.5F, 4, 4, 5)
				.texOffs(84, 0).addBox(-1.5F, -2.4F, -6.5F, 3, 3, 3), PartPose.offsetAndRotation(0, -7.5F, -0.5F, -0.35F, 0, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(98, 0).mirror().addBox(-1, -4, -0.5F, 2, 4, 1), PartPose.offsetAndRotation(1.7F, -2.6F, 1, 0, -0.25F, 0.95F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(98, 0).addBox(-1, -4, -0.5F, 2, 4, 1), PartPose.offsetAndRotation(-1.7F, -2.6F, 1, 0, 0.25F, -0.95F));
		horn(head, "left_horn", 1);
		horn(head, "right_horn", -1);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(114, 0).addBox(-0.5F, 0, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -3.5F, 8.2F, 0.3F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(0, 16).addBox(-1, -1, -1, 2, 12, 2);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(8, 16).addBox(-1.5F, -4, -2, 3, 8, 4)
				.texOffs(22, 16).addBox(-1, 3, 0, 2, 8, 2);
		legs(root, front, hind, 13, 13, 1.9F, -5.5F, 5.8F);
		return LayerDefinition.create(mesh, 128, 32);
	}

	/** Leans back and out, then bends up again. */
	private static void horn(PartDefinition head, String name, int side) {
		head.addOrReplaceChild(name, CubeListBuilder.create()
						.texOffs(106, 0).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(side * 1.1F, -3.3F, -0.8F, -0.5F, 0, side * 0.18F))
				.addOrReplaceChild("top", CubeListBuilder.create()
						.texOffs(110, 0).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -3.7F, 0, 0.4F, 0, -side * 0.12F));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		for (ModelPart horn : new ModelPart[] {leftHorn, rightHorn}) {
			horn.visible = !state.isBaby;
			horn.getChild("top").visible = state.variant == 0;
		}
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F;
		neck.yRot += Math.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD * 0.8F;
		walk(state, 1.2F, leftFront, rightFront, leftHind, rightHind);
		// In a leap its legs hang straight.
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.xRot *= 1 - 0.8F * shown.airborne();
		}
		// The tail is never still.
		tail.zRot += Mth.sin(state.ageInTicks * 0.6F) * 0.5F;
		float twitch = Math.max(0, Mth.sin(state.ageInTicks * 0.13F) - 0.9F) * 5;
		leftEar.zRot += twitch * 0.5F;

		neck.xRot += 1.95F * shown.low() + 0.3F * state.bite;
		head.xRot -= 0.6F * shown.low();
		neck.y += 3 * shown.low();
		lieDown(state.rest, 9.4F, 1.5F, body, leftFront, rightFront, leftHind, rightHind);
		leftFront.z += 5 * state.rest;
		rightFront.z += 4 * state.rest;
		leftHind.y -= 0.8F * state.rest;
		rightHind.y -= 0.8F * state.rest;
	}
}
