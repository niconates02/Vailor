package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Low, long, elbows out. The whole body bends as it runs. The tail is as long as it has grown. */
public class LizardModel extends AnimalModel {
	private static final float SHORTEST = 0.01F;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tailEnd;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public LizardModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		tailEnd = tail.getChild("end");
		leftFront = body.getChild("left_front_leg");
		rightFront = body.getChild("right_front_leg");
		leftHind = body.getChild("left_hind_leg");
		rightHind = body.getChild("right_hind_leg");
	}

	/** Texture positions match art/desert.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -1, -3, 3, 2, 6), PartPose.offsetAndRotation(0, 21.8F, 0, -0.12F, 0, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(18, 0).addBox(-1.5F, -1.2F, -4, 3, 2, 4), PartPose.offsetAndRotation(0, -0.3F, -2.8F, -0.1F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
						.texOffs(0, 8).addBox(-1, -0.5F, 0, 2, 1, 5), PartPose.offsetAndRotation(0, -0.2F, 2.8F, -0.1F, 0, 0))
				.addOrReplaceChild("end", CubeListBuilder.create()
						.texOffs(14, 8).addBox(-0.5F, -0.4F, 0, 1, 1, 5), PartPose.offset(0, 0, 4.7F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left" : "right";
			CubeListBuilder leg = CubeListBuilder.create().mirror(side < 0)
					.texOffs(26, 8).addBox(side > 0 ? 0 : -3, -0.5F, -0.5F, 3, 1, 1);
			body.addOrReplaceChild(name + "_front_leg", leg, PartPose.offsetAndRotation(side * 1.2F, 0.6F, -2, 0, side * 0.35F, side * 0.4F));
			body.addOrReplaceChild(name + "_hind_leg", leg, PartPose.offsetAndRotation(side * 1.2F, 0.4F, 2, 0, side * -0.45F, side * 0.4F));
		}
		return LayerDefinition.create(mesh, 48, 16);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float speed = Math.min(1, state.walkAnimationSpeed * 2);
		float phase = state.walkAnimationPos * 1.6F;
		float swing = Mth.cos(phase) * 0.6F * speed;
		leftFront.yRot += swing;
		rightHind.yRot -= swing;
		rightFront.yRot += swing;
		leftHind.yRot -= swing;
		body.yRot += Mth.sin(phase) * 0.18F * speed;
		tail.yRot -= Mth.sin(phase - 0.8F) * 0.4F * speed;
		tailEnd.yRot -= Mth.sin(phase - 1.6F) * 0.6F * speed;
		tailEnd.yRot += Mth.sin(state.ageInTicks * 0.05F) * 0.12F + 0.5F * state.rest;
		head.yRot += Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD - body.yRot;
		head.xRot -= 0.4F * state.bite;

		// In the sun: belly on the ground, chin up, legs flat. Now and then it does a press-up.
		float pressUp = Math.max(0, Mth.sin(state.ageInTicks * 0.03F) - 0.75F) * 4 * Math.abs(Mth.sin(state.ageInTicks * 0.35F)) * state.rest;
		body.y += (1 - pressUp) * state.rest;
		body.xRot += 0.12F * state.rest - 0.12F * pressUp;
		head.xRot -= 0.25F * state.rest;
		for (ModelPart leg : new ModelPart[] {leftFront, leftHind}) {
			leg.zRot -= 0.35F * (state.rest - pressUp);
		}
		for (ModelPart leg : new ModelPart[] {rightFront, rightHind}) {
			leg.zRot += 0.35F * (state.rest - pressUp);
		}

		float grown = state instanceof DesertRenderState small ? small.tail : 1;
		tail.zScale = Math.max(SHORTEST, Math.min(1, 0.2F + grown));
		tailEnd.zScale = Math.max(SHORTEST, grown);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		DesertRenderState state = new DesertRenderState();
		state.tail = 0;
		return Map.of("without a tail", state);
	}
}
