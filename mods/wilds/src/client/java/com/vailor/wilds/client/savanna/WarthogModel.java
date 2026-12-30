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

/** A bare barrel under a long mane, a broad flat face with warts, and tusks that curl up. */
public class WarthogModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tusks;
	private final ModelPart mane;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public WarthogModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tusks = head.getChild("tusks");
		mane = body.getChild("mane");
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
				.texOffs(0, 0).addBox(-4, -5, -8, 8, 9, 8)
				.texOffs(32, 0).addBox(-3.5F, -4.5F, 0, 7, 8, 8), PartPose.offset(0, 13, 1));
		body.addOrReplaceChild("mane", CubeListBuilder.create()
				.texOffs(62, 0).addBox(-1.5F, -1.5F, -9.5F, 3, 2, 14), PartPose.offset(0, -5, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 20).addBox(-3.5F, -4, -6, 7, 7, 6)
				.texOffs(28, 20).addBox(-2.5F, -1, -12, 5, 4, 6)
				.texOffs(52, 20).addBox(-4.5F, 0, -5.5F, 1, 2, 2)
				.texOffs(52, 20).mirror().addBox(3.5F, 0, -5.5F, 1, 2, 2)
				.texOffs(74, 20).mirror(false).addBox(-4, -6.5F, -1.5F, 2, 3, 1)
				.texOffs(74, 20).mirror().addBox(2, -6.5F, -1.5F, 2, 3, 1), PartPose.offsetAndRotation(0, -1, -7.5F, 0.35F, 0, 0));
		head.addOrReplaceChild("tusks", CubeListBuilder.create()
				.texOffs(60, 20).addBox(-4.5F, 0.8F, -10.5F, 2, 1, 1)
				.texOffs(60, 20).mirror().addBox(2.5F, 0.8F, -10.5F, 2, 1, 1)
				.texOffs(68, 20).mirror(false).addBox(-4.5F, -2.2F, -10.5F, 1, 3, 1)
				.texOffs(68, 20).mirror().addBox(3.5F, -2.2F, -10.5F, 1, 3, 1), PartPose.ZERO);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(82, 20).addBox(-0.5F, 0, 0, 1, 6, 1)
				.texOffs(88, 20).addBox(-1, 5.5F, 0, 2, 3, 1), PartPose.offsetAndRotation(0, -3.5F, 7.6F, 0.2F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(96, 20).addBox(-1.5F, -1, -1.5F, 3, 8, 3);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(108, 20).addBox(-1.5F, -2, -1.5F, 3, 9, 3);
		legs(root, front, hind, 17, 17, 2.4F, -4.5F, 7);
		return LayerDefinition.create(mesh, 128, 36);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		tusks.visible = !state.isBaby;
		mane.visible = !state.isBaby;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
		head.yRot += Math.clamp(state.yRot, -35, 35) * Mth.DEG_TO_RAD;
		walk(state, 1.1F, leftFront, rightFront, leftHind, rightHind);
		tail.zRot += Mth.sin(state.ageInTicks * 0.25F) * 0.2F;
		// The tail goes straight up as soon as it runs.
		tail.xRot += 2.9F * Math.clamp((state.walkAnimationSpeed - 0.5F) * 3, 0, 1);

		// It eats on its knees.
		float low = shown.low();
		body.xRot += 0.36F * low;
		body.y += 1.6F * low;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront}) {
			leg.y += 5.2F * low;
			leg.xRot += 1.45F * low;
		}
		head.xRot += (0.1F + Mth.sin(state.ageInTicks * 0.4F) * 0.08F) * low;
		head.y -= 0.8F * low;
		mane.yScale = 1 + 0.4F * shown.threat();
		head.xRot += 0.35F * shown.threat();
		head.y += 1.2F * shown.threat();
		rightFront.xRot += (Mth.sin(state.ageInTicks * 0.6F) * 0.7F - 0.3F) * shown.threat() * (1 - Math.min(1, state.walkAnimationSpeed * 2));
		head.xRot -= 0.8F * state.bite;
		lieDown(state.rest, 5, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
	}
}
