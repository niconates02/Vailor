package com.vailor.wilds.client.dappled;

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

/** A barrel of a bird with a bare head. The tail is a folded strip until it opens into a fan. */
public class TurkeyModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart beard;
	private final ModelPart tail;
	private final ModelPart fan;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public TurkeyModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		beard = body.getChild("beard");
		tail = body.getChild("tail");
		fan = body.getChild("fan");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/dappled.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -3.5F, -4, 6, 7, 8), PartPose.offsetAndRotation(0, 14.5F, 0, -0.12F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(28, 0).addBox(-1, -5, -1, 2, 6, 2), PartPose.offsetAndRotation(0, -2, -3.2F, 0.2F, 0, 0));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(36, 0).addBox(-1.5F, -3, -2, 3, 3, 3)
				.texOffs(48, 0).addBox(-0.5F, -1.6F, -4, 1, 1, 2)
				.texOffs(54, 0).addBox(-0.5F, -2, -2.9F, 1, 3, 1, new CubeDeformation(0.08F))
				.texOffs(58, 0).addBox(-0.5F, 0, -1.9F, 1, 2, 1), PartPose.offsetAndRotation(0, -4.6F, 0, -0.08F, 0, 0));
		body.addOrReplaceChild("beard", CubeListBuilder.create()
				.texOffs(36, 8).addBox(-0.5F, 0, -0.5F, 1, 3, 1), PartPose.offsetAndRotation(0, 0.5F, -4.2F, 0.1F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(16, 15).addBox(-2, -0.5F, 0, 4, 1, 6), PartPose.offsetAndRotation(0, -1.6F, 3.4F, -0.35F, 0, 0));
		body.addOrReplaceChild("fan", CubeListBuilder.create()
				.texOffs(0, 30).addBox(-7.5F, -10, -0.5F, 15, 10, 1), PartPose.offsetAndRotation(0, 0.5F, 4, -0.3F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 15).addBox(0, 0, 0, 1, 5, 7), PartPose.offset(3, -2.8F, -3));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 15).addBox(-1, 0, 0, 1, 5, 7), PartPose.offset(-3, -2.8F, -3));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(0, 42).addBox(0, -0.5F, 0, 8, 1, 5), PartPose.offset(3, -2, -2.5F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(0, 42).addBox(-8, -0.5F, 0, 8, 1, 5), PartPose.offset(-3, -2, -2.5F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(42, 8).addBox(-0.5F, 0, -0.5F, 1, 5, 1)
				.texOffs(46, 8).addBox(-1.5F, 5, -2, 3, 1, 3), PartPose.offset(1.6F, 18, 0.4F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror()
				.texOffs(42, 8).addBox(-0.5F, 0, -0.5F, 1, 5, 1)
				.texOffs(46, 8).addBox(-1.5F, 5, -2, 3, 1, 3), PartPose.offset(-1.6F, 18, 0.4F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float air = shown.airborne();
		float proud = shown.threat();
		boolean flying = air > 0.2F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		fan.visible = proud > 0.05F;
		tail.visible = !fan.visible;
		// Opens from the bottom up.
		fan.yScale = 0.2F + 0.8F * proud;
		fan.xScale = 0.3F + 0.7F * proud;
		neck.yRot += Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos * 0.8F) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.2F * air;
		rightLeg.xRot -= step - 1.2F * air;
		neck.z -= Math.abs(step) * 0.8F;
		// Puffed up: neck drawn in, wings let down.
		neck.xRot -= 0.5F * proud;
		neck.y += 1.5F * proud;
		leftFolded.zRot -= 0.25F * proud;
		rightFolded.zRot += 0.25F * proud;
		leftFolded.y += proud;
		rightFolded.y += proud;
		float beat = Mth.sin(state.ageInTicks * 1.4F) * 0.9F;
		leftWing.zRot -= beat;
		rightWing.zRot += beat;
		neck.xRot += (1.7F + 0.2F * Mth.sin(state.ageInTicks * 0.8F)) * shown.low() + 1.7F * state.bite;
		neck.xRot += 0.9F * air;
		body.y += 5 * state.rest;
		// Its legs fold away under it.
		leftLeg.y += 5 * state.rest;
		rightLeg.y += 5 * state.rest;
		leftLeg.yScale = rightLeg.yScale = 1 - 0.85F * state.rest;
		neck.y += 2 * state.rest;
	}
}
