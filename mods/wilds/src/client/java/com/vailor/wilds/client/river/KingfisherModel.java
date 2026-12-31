package com.vailor.wilds.client.river;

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

/** Nearly all head and bill, with hardly any tail. The fish in its bill only shows after a dive. */
public class KingfisherModel extends GestureModel {
	private final ModelPart all;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart fish;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public KingfisherModel(ModelPart root) {
		super(root);
		all = root.getChild("all");
		body = all.getChild("body");
		head = all.getChild("head");
		fish = head.getChild("fish");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = all.getChild("left_leg");
		rightLeg = all.getChild("right_leg");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition all = mesh.getRoot().addOrReplaceChild("all", CubeListBuilder.create(), PartPose.offset(0, 22, 0));
		PartDefinition body = all.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -3, 4, 4, 6), PartPose.offsetAndRotation(0, -1.8F, 0.6F, -0.8F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(50, 6).addBox(-1.5F, 0, 0, 3, 1, 2), PartPose.offset(0, -1.5F, 3));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 10).addBox(0, 0, 0, 1, 3, 5), PartPose.offset(2, -2.2F, -1.8F));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 10).addBox(-1, 0, 0, 1, 3, 5), PartPose.offset(-2, -2.2F, -1.8F));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(12, 10).addBox(0, 0, 0, 6, 1, 4), PartPose.offset(2, -2, -2));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(12, 10).addBox(-6, 0, 0, 6, 1, 4), PartPose.offset(-2, -2, -2));
		PartDefinition head = all.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(20, 0).addBox(-2.5F, -4, -2.5F, 5, 4, 5)
				.texOffs(40, 0).addBox(-0.5F, -2, -7.5F, 1, 1, 5)
				.texOffs(40, 6).addBox(-1.5F, -3.5F, 2.5F, 3, 2, 1), PartPose.offset(0, -3.6F, -1.4F));
		head.addOrReplaceChild("fish", CubeListBuilder.create()
				.texOffs(34, 10).addBox(-2.5F, -1, -0.5F, 5, 2, 1), PartPose.offset(0, -1.3F, -6.2F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 10).addBox(-0.5F, 0, -0.5F, 1, 2, 1);
		all.addOrReplaceChild("left_leg", leg, PartPose.offset(1, 0, 0.5F));
		all.addOrReplaceChild("right_leg", leg, PartPose.offset(-1, 0, 0.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float hover = shown.high();
		float plunge = shown.threat();
		float air = Math.max(shown.airborne(), Math.max(hover, plunge));
		boolean flying = air > 0.3F && plunge < 0.4F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		fish.visible = shown.low() > 0.3F;

		head.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		body.xRot += 0.8F * air;
		head.y += 1.4F * air;
		head.z -= 1.4F * air;
		// Upright on whirring wings, bill down. Then all of it turns into an arrow.
		all.xRot += -0.6F * hover + 1.35F * plunge;
		head.xRot += 1.1F * hover;
		float beat = Mth.sin(state.ageInTicks * (1.4F + 0.7F * hover)) * 0.95F;
		leftWing.zRot -= beat;
		rightWing.zRot += beat;
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.2F * air;
		rightLeg.xRot -= step - 1.2F * air;

		body.xRot += 0.3F * state.bite;
		head.xRot += 0.6F * state.bite;
		// Throws its head back to swallow.
		head.xRot -= 0.35F * shown.low() * (1 - air);
		head.xRot += 0.25F * state.rest;
		head.y += 0.8F * state.rest;
	}
}
