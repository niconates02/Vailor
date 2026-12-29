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

/** Mostly neck and legs, higher at the shoulder than the hip. */
public class GiraffeModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public GiraffeModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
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
				.texOffs(0, 0).addBox(-5.5F, -6, -10, 11, 12, 20), PartPose.offsetAndRotation(0, -5, 0, -0.2F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(62, 0).addBox(-2.5F, -30, -3, 5, 33, 6)
				.texOffs(84, 0).addBox(-0.5F, -31, 3, 1, 31, 2), PartPose.offsetAndRotation(0, -4, -7, 0.5F, 0, 0));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(90, 0).addBox(-3, -4, -5, 6, 6, 7)
				.texOffs(90, 13).addBox(-2, -2, -11, 4, 4, 6)
				.texOffs(110, 13).addBox(-2.5F, -8, 0, 1, 4, 1)
				.texOffs(110, 13).addBox(1.5F, -8, 0, 1, 4, 1)
				.texOffs(114, 13).addBox(-3, -9.5F, -0.5F, 2, 2, 2)
				.texOffs(114, 13).addBox(1, -9.5F, -0.5F, 2, 2, 2)
				.texOffs(110, 18).addBox(3, -4, 0, 5, 2, 1)
				.texOffs(110, 18).mirror().addBox(-8, -4, 0, 5, 2, 1), PartPose.offsetAndRotation(0, -29, 0, 0.05F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(90, 23).addBox(-0.5F, 0, 0, 1, 10, 1)
				.texOffs(94, 23).addBox(-1, 9, -0.5F, 2, 6, 2), PartPose.offsetAndRotation(0, -5, 9.5F, 0.35F, 0, 0));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 32).addBox(-2, 0, -2, 4, 26, 4);
		legs(root, leg, leg, -2, -2, 3.4F, -7.5F, 7.5F);
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		neck.xRot += state.xRot * Mth.DEG_TO_RAD * 0.35F;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		neck.yRot += Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD * 0.35F;
		head.yRot += Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD * 0.5F;
		// Both legs of a side move together, which no horse does.
		float swing = Mth.cos(state.walkAnimationPos * 0.45F) * 0.7F * Math.min(1, state.walkAnimationSpeed);
		leftFront.xRot += swing;
		leftHind.xRot += swing * 0.9F;
		rightFront.xRot -= swing;
		rightHind.xRot -= swing * 0.9F;
		neck.xRot += Mth.sin(state.walkAnimationPos * 0.45F) * 0.09F * Math.min(1, state.walkAnimationSpeed);
		tail.zRot += Mth.sin(state.ageInTicks * 0.1F) * 0.2F;
		// Stretches into the treetop, nibbling.
		neck.xRot -= 0.22F * shown.high();
		head.xRot -= (0.35F + 0.08F * Mth.sin(state.ageInTicks * 0.5F)) * shown.high();
		neck.xRot += 0.4F * state.bite;
		lieDown(state.rest, 21, 1.45F, body, leftFront, rightFront, leftHind, rightHind);
	}
}
