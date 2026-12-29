package com.vailor.wilds.client.forest;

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

/** White head and tail on a dark body, a hooked bill, and wings like planks with fingers. */
public class EagleModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public EagleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Upright when perched: the chest looks forward and the tail points down.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -3, -5.5F, 7, 7, 6)
				.texOffs(26, 0).addBox(-2.5F, -2.8F, 0.5F, 5, 5, 6), PartPose.offsetAndRotation(0, 15.5F, 0, -0.95F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(48, 0).addBox(-2.5F, -0.5F, 0, 5, 1, 7), PartPose.offsetAndRotation(0, -1.5F, 4.5F, 0.1F, 0, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-2, -3.5F, -3, 4, 5, 5)
				.texOffs(18, 16).addBox(-1, -2, -6, 2, 2, 3)
				.texOffs(28, 16).addBox(-1, 0, -6, 2, 1, 1)
				.texOffs(60, 16).addBox(-2.5F, -2.7F, -3.6F, 5, 1, 3), PartPose.offsetAndRotation(0, -0.5F, -6, 0.95F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(72, 0).addBox(-0.5F, 0, 0, 2, 5, 9)
				.texOffs(76, 16).addBox(-0.2F, 0.6F, 8, 1, 3, 5), PartPose.offsetAndRotation(3.4F, -3.6F, -4.5F, 0.04F, -0.1F, -0.1F));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(72, 0).addBox(-1.5F, 0, 0, 2, 5, 9)
				.texOffs(76, 16).addBox(-0.8F, 0.6F, 8, 1, 3, 5), PartPose.offsetAndRotation(-3.4F, -3.6F, -4.5F, 0.04F, 0.1F, 0.1F));
		wing(body, "left_wing", false);
		wing(body, "right_wing", true);
		CubeListBuilder leg = CubeListBuilder.create()
				.texOffs(34, 16).addBox(-1, -1, -1, 2, 3, 2, new CubeDeformation(0.25F))
				.texOffs(42, 16).addBox(-0.5F, 2, -0.5F, 1, 3, 1)
				.texOffs(46, 16).addBox(-1.5F, 4.2F, -2.5F, 3, 1, 4, new CubeDeformation(-0.1F));
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.7F, 19, 0.5F));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.7F, 19, 0.5F));
		return LayerDefinition.create(mesh, 96, 48);
	}

	private static void wing(PartDefinition body, String name, boolean right) {
		int side = right ? -1 : 1;
		PartDefinition inner = body.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(0, 27).addBox(right ? -10 : 0, -0.5F, 0, 10, 1, 8), PartPose.offset(side * 2.5F, -2, -4));
		inner.addOrReplaceChild("tip", CubeListBuilder.create().mirror(right)
				.texOffs(36, 27).addBox(right ? -11 : 0, -0.5F, 0, 11, 1, 8), PartPose.offset(side * 10, 0, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float air = shown(state).airborne();
		boolean flying = air > 0.3F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		head.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * 0.8F * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot = step + 1.3F * air;
		rightLeg.xRot = -step + 1.3F * air;
		body.xRot += 0.95F * air;
		head.xRot -= 0.95F * air;
		tail.xScale = 1 + 0.5F * air;
		// Flat wings, a few beats, a long glide.
		float beat = Mth.sin(state.ageInTicks * 0.5F) * 0.55F * Math.max(0, Mth.sin(state.ageInTicks * 0.05F));
		leftWing.zRot -= 0.05F + beat;
		rightWing.zRot += 0.05F + beat;
		leftTip.zRot -= 0.08F + beat * 0.6F;
		rightTip.zRot += 0.08F + beat * 0.6F;
		// Talons first.
		leftLeg.xRot -= 2 * state.bite * air;
		rightLeg.xRot -= 2 * state.bite * air;
		head.xRot += 0.6F * state.bite;
		float rest = state.rest * (1 - air);
		// Chin on its chest.
		body.y += 2 * rest;
		head.xRot += 0.35F * rest;
		head.z += 1.2F * rest;
	}
}
