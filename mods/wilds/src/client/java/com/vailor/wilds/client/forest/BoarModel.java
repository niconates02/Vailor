package com.vailor.wilds.client.forest;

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

/** All shoulders: a wedge of bristles with small hips, a long snout and tusks. */
public class BoarModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tusks;
	private final ModelPart mane;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public BoarModel(ModelPart root) {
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

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// All shoulder, and little behind.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -6, -8, 8, 11, 8)
				.texOffs(32, 0).addBox(-3.5F, -4.5F, 0, 7, 8, 8), PartPose.offset(0, 13, 1));
		body.addOrReplaceChild("mane", CubeListBuilder.create()
				.texOffs(62, 0).addBox(-1, -2, -9, 2, 3, 13), PartPose.offsetAndRotation(0, -5.5F, 0, -0.1F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-3, -4, -6, 6, 7, 7)
				.texOffs(26, 19).addBox(-2, -1, -11, 4, 4, 5)
				.texOffs(44, 19).addBox(-3.5F, -6.5F, -1, 2, 3, 1)
				.texOffs(44, 19).mirror().addBox(1.5F, -6.5F, -1, 2, 3, 1), PartPose.offsetAndRotation(0, -0.5F, -7.5F, 0.3F, 0, 0));
		head.addOrReplaceChild("tusks", CubeListBuilder.create()
				.texOffs(50, 19).addBox(-2.7F, -0.5F, -9.5F, 1, 3, 1)
				.texOffs(50, 19).mirror().addBox(1.7F, -0.5F, -9.5F, 1, 3, 1), PartPose.ZERO);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(54, 19).addBox(-0.5F, 0, 0, 1, 5, 1), PartPose.offsetAndRotation(0, -3.5F, 7.8F, 0.3F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(58, 19).addBox(-1.5F, -1, -1.5F, 3, 8, 3);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(70, 19).addBox(-1.5F, -2, -1.5F, 3, 9, 3);
		legs(root, front, hind, 17, 17, 2.2F, -4.5F, 7);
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
		tail.zRot += Mth.sin(state.ageInTicks * 0.3F) * 0.35F;
		tail.xRot += 1.6F * Math.clamp((state.walkAnimationSpeed - 0.6F) * 3, 0, 1);

		// Rooting: the snout shoves along the ground.
		head.xRot += (0.33F + Mth.sin(state.ageInTicks * 0.45F) * 0.1F) * shown.low();
		head.y += 0.4F * shown.low();
		body.xRot += 0.1F * shown.low();
		// Bristles up, head low, one hoof scraping.
		mane.yScale = 1 + 0.5F * shown.threat();
		head.xRot += 0.35F * shown.threat();
		head.y += 1.5F * shown.threat();
		rightFront.xRot += (Mth.sin(state.ageInTicks * 0.6F) * 0.7F - 0.3F) * shown.threat() * (1 - Math.min(1, state.walkAnimationSpeed * 2));
		head.xRot -= 0.8F * state.bite;
		lieDown(state.rest, 5, 1.4F, body, leftFront, rightFront, leftHind, rightHind);
	}
}
