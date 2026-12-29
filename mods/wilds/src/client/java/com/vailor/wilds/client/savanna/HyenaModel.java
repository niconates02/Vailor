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

/** All shoulder and jaw: a back that slopes to low hips, round ears and a bristling ridge. */
public class HyenaModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart ridge;
	private final ModelPart crest;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public HyenaModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		jaw = head.getChild("jaw");
		ridge = body.getChild("ridge");
		crest = neck.getChild("crest");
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
				.texOffs(0, 0).addBox(-4, -4.5F, -8, 8, 10, 9)
				.texOffs(34, 0).addBox(-3.5F, -4, 1, 7, 7, 8), PartPose.offsetAndRotation(0, 9, 0, -0.3F, 0, 0));
		// Rooted in the back, not standing on it.
		body.addOrReplaceChild("ridge", CubeListBuilder.create()
				.texOffs(64, 0).addBox(-1, -1.6F, -5, 2, 2, 10), PartPose.offset(0, -4.3F, -2.5F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(88, 0).addBox(-3, -3.5F, -6, 6, 7, 8), PartPose.offsetAndRotation(0, -1, -7, -0.2F, 0, 0));
		neck.addOrReplaceChild("crest", CubeListBuilder.create()
				.texOffs(66, 15).addBox(-1, -1.6F, -4, 2, 2, 7), PartPose.offset(0, -3.3F, -1));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-3.5F, -3.5F, -5, 7, 6, 6)
				.texOffs(26, 19).addBox(-2, -1.5F, -8.5F, 4, 4, 4)
				.texOffs(42, 19).addBox(-4.8F, -5.5F, -1, 3, 3, 1)
				.texOffs(42, 19).mirror().addBox(1.8F, -5.5F, -1, 3, 3, 1), PartPose.offsetAndRotation(0, -1, -6, 0.6F, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(50, 19).addBox(-1.5F, 0, -3.7F, 3, 1, 5), PartPose.offset(0, 2.2F, -4.5F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(84, 15).addBox(-1, 0, -1, 2, 4, 2)
				.texOffs(92, 15).addBox(-1.5F, 3.5F, -1.5F, 3, 5, 3), PartPose.offsetAndRotation(0, -3, 8.5F, 0.6F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(0, 31).addBox(-1.5F, 0, -1.5F, 3, 12, 3)
				.texOffs(12, 31).addBox(-2, 11, -2.7F, 4, 2, 4);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(28, 31).addBox(-1.5F, -4, -2.5F, 3, 8, 5)
				.texOffs(44, 31).addBox(-1, 3, -0.3F, 2, 6, 3).texOffs(12, 31).addBox(-2, 8, -1.7F, 4, 2, 4);
		legs(root, front, hind, 11, 14, 2.6F, -5.5F, 6);
		return LayerDefinition.create(mesh, 128, 48);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		look(head, state);
		walk(state, 1.1F, leftFront, rightFront, leftHind, rightHind);
		tail.zRot += Mth.sin(state.ageInTicks * 0.15F) * 0.2F;
		neck.xRot += 0.4F * shown.low();
		ridge.yScale = crest.yScale = 1 + 0.9F * shown.threat();
		tail.xRot += 1.5F * shown.threat();
		// Laughing, its whole head shakes.
		float laugh = shown.threat() * Mth.sin(state.ageInTicks * 1.3F);
		head.xRot += laugh * 0.07F - 0.3F * state.bite;
		jaw.xRot += 0.45F * shown.threat() + laugh * 0.15F + 0.8F * state.bite;
		lieDown(state.rest, 8, 1.45F, body, leftFront, rightFront, leftHind, rightHind);
		// The slope of its back goes when it lies down.
		body.y += 2.3F * state.rest;
		body.xRot += 0.2F * state.rest;
		neck.xRot -= 0.2F * state.rest;
		leftFront.y += 1.7F * state.rest;
		rightFront.y += 1.7F * state.rest;
		leftHind.y -= 1.7F * state.rest;
		rightHind.y -= 1.7F * state.rest;
	}
}
