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

/** A boat with a neck. Tips right over to feed, and stretches out to fly. */
public class DuckModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftFoot;
	private final ModelPart rightFoot;

	public DuckModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
		leftFoot = leftLeg.getChild("foot");
		rightFoot = rightLeg.getChild("foot");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -3, -4.5F, 6, 5, 9), PartPose.offset(0, 19, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(30, 0).addBox(-2, -1, 0, 4, 2, 3), PartPose.offsetAndRotation(0, -1.6F, 4, 0.35F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(44, 0).addBox(-1.5F, -3, -1.5F, 3, 4, 3), PartPose.offsetAndRotation(0, -2.5F, -2.8F, 0.1F, 0, 0));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 14).addBox(-2, -4, -2.5F, 4, 4, 4)
				.texOffs(16, 14).addBox(-1.5F, -1.6F, -5.3F, 3, 1, 3), PartPose.offsetAndRotation(0, -2.2F, 0, -0.1F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(28, 14).addBox(0, 0, 0, 1, 4, 8), PartPose.offsetAndRotation(2.8F, -2.8F, -2.5F, 0.08F, 0, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(28, 14).addBox(-1, 0, 0, 1, 4, 8), PartPose.offsetAndRotation(-2.8F, -2.8F, -2.5F, 0.08F, 0, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(0, 26).addBox(0, -0.5F, 0, 9, 1, 5), PartPose.offset(2.7F, -2, -2.5F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(0, 26).addBox(-9, -0.5F, 0, 9, 1, 5), PartPose.offset(-2.7F, -2, -2.5F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(46, 14).addBox(-0.5F, 0, -0.5F, 1, 2, 1);
		CubeListBuilder foot = CubeListBuilder.create().texOffs(46, 17).addBox(-1.5F, 0, -2.5F, 3, 1, 3);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.45F, 21, 0.5F))
				.addOrReplaceChild("foot", foot, PartPose.offset(0, 2, 0));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.45F, 21, 0.5F))
				.addOrReplaceChild("foot", foot, PartPose.offset(0, 2, 0));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float air = shown.airborne();
		boolean flying = air > 0.2F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		neck.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.4F * air;
		rightLeg.xRot += -step + 1.4F * air;
		// The soles trail behind it instead of facing forward.
		leftFoot.xRot += 1.3F * air;
		rightFoot.xRot += 1.3F * air;
		body.zRot += step * 0.14F;
		neck.xRot += 1.15F * air;
		head.xRot -= 1.15F * air;
		float beat = Mth.sin(state.ageInTicks * 1.3F);
		leftWing.zRot -= 0.15F + 0.8F * beat;
		rightWing.zRot += 0.15F + 0.8F * beat;

		// Tail in the air, head under water.
		float down = shown.low();
		body.xRot += 1.3F * down;
		body.y += 1.5F * down;
		neck.xRot += (0.35F + 0.15F * Mth.sin(state.ageInTicks * 0.4F)) * down;
		leftLeg.y -= 1 * down;
		rightLeg.y -= 1 * down;
		leftLeg.z += 1.8F * down;
		rightLeg.z += 1.8F * down;
		leftLeg.xRot += (1.6F + 0.5F * Mth.sin(state.ageInTicks * 0.6F)) * down;
		rightLeg.xRot += (1.6F - 0.5F * Mth.sin(state.ageInTicks * 0.6F)) * down;
		neck.xRot += 0.8F * state.bite;

		// Asleep with its bill in its back.
		body.y += 2.8F * state.rest;
		neck.y += 1.5F * state.rest;
		neck.z += 1.2F * state.rest;
		neck.yRot += 2.8F * state.rest;
	}
}
