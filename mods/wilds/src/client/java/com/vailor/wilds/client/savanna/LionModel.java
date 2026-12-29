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

/** A long cat with heavy paws. Only the grown male wears the mane. */
public class LionModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart mane;
	private final ModelPart ruff;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public LionModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		mane = head.getChild("mane");
		ruff = body.getChild("ruff");
		tail = body.getChild("tail");
		tailTip = tail.getChild("tail_tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Deep chest, tucked belly, and shoulders that stand above the back.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.5F, -4, -10, 9, 9, 10)
				.texOffs(0, 19).addBox(-4, -4, 0, 8, 7, 11), PartPose.offset(0, 8.5F, 0));
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(96, 0).addBox(-3.5F, 0, 0, 7, 3, 8), PartPose.offsetAndRotation(0, -5.2F, -9.5F, -0.14F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(40, 0).addBox(-4, -4, -6, 8, 7, 7)
				.texOffs(70, 0).addBox(-2.5F, -1, -10, 5, 3, 4)
				.texOffs(88, 0).addBox(-4.5F, -6, -3, 3, 3, 1)
				.texOffs(88, 0).mirror().addBox(1.5F, -6, -3, 3, 3, 1), PartPose.offset(0, -4, -10));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(70, 7).addBox(-2, 0, -4, 4, 1, 4), PartPose.offset(0, 2, -5.5F));
		// A ring round the face, then hair that falls back to the withers and down to the chest.
		head.addOrReplaceChild("mane", CubeListBuilder.create()
				.texOffs(40, 14).addBox(-6, -6.5F, -2, 12, 12, 4), PartPose.ZERO)
				.addOrReplaceChild("fall", CubeListBuilder.create()
						.texOffs(72, 14).addBox(-6.5F, -6, 0, 13, 14, 6), PartPose.offsetAndRotation(0, -0.5F, 0.5F, -0.32F, 0, 0));
		body.addOrReplaceChild("ruff", CubeListBuilder.create()
				.texOffs(0, 37).addBox(-5.5F, -5.6F, 0, 11, 9, 10)
				.texOffs(74, 50).addBox(-3.5F, 1, -1.5F, 7, 7, 5), PartPose.offset(0, 0, -11));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(68, 37).addBox(-0.5F, 0, 0, 1, 1, 9), PartPose.offsetAndRotation(0, -3, 10.5F, -0.9F, 0, 0))
				.addOrReplaceChild("tail_tip", CubeListBuilder.create()
						.texOffs(68, 37).addBox(-0.5F, 0, 0, 1, 1, 9)
						.texOffs(88, 37).addBox(-1, -0.5F, 8, 2, 2, 4), PartPose.offsetAndRotation(0, 0, 8.5F, 0.7F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(0, 56).addBox(-2, -1, -2, 4, 11, 4)
				.texOffs(16, 56).addBox(-2.5F, 9, -3.5F, 5, 2, 6);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(38, 56).addBox(-2, -4, -3, 4, 9, 6)
				.texOffs(58, 56).addBox(-1.5F, 5, -1, 3, 5, 3).texOffs(16, 56).addBox(-2.5F, 9, -3, 5, 2, 6);
		legs(root, front, hind, 13, 13, 2.9F, -7, 8);
		return LayerDefinition.create(mesh, 128, 72);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		boolean maned = state.variant == 0 && !state.isBaby;
		mane.visible = maned;
		ruff.visible = maned;
		look(head, state);
		walk(state, 1, leftFront, rightFront, leftHind, rightHind);
		tail.yRot += Mth.sin(state.ageInTicks * 0.08F) * 0.2F;
		tailTip.yRot += Mth.sin(state.ageInTicks * 0.08F - 1) * 0.35F;

		// Belly to the ground, head level: something is about to be hunted.
		float crouch = 2.5F * shown.low();
		body.y += crouch;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += crouch;
			leg.yScale = 1 - crouch / 11;
		}
		head.y += 2 * shown.low() + 1.5F * shown.threat();
		tail.xRot += 0.5F * shown.low() + 0.7F * shown.threat();
		float gape = 0.75F * shown.threat() + 0.9F * state.bite;
		jaw.xRot += gape;
		head.xRot -= gape * 0.25F;
		lieDown(state.rest, 7, 1.45F, body, leftFront, rightFront, leftHind, rightHind);
		// The belly goes further down than the legs do.
		body.y += 2.8F * state.rest;
		ruff.y -= 2.4F * state.rest;
		tail.xRot += 0.55F * state.rest;
		tailTip.xRot -= 0.35F * state.rest;
		tail.yRot += 0.8F * state.rest;
	}
}
