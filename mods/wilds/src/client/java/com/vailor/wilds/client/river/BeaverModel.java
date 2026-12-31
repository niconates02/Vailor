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

/** A round brown block on short legs, with two orange teeth and a paddle for a tail. A stick lies across its mouth while it builds. */
public class BeaverModel extends GestureModel {
	private final ModelPart whole;
	private final ModelPart head;
	private final ModelPart stick;
	private final ModelPart tail;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public BeaverModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		head = whole.getChild("head");
		stick = head.getChild("stick");
		tail = whole.getChild("tail");
		leftArm = whole.getChild("left_arm");
		rightArm = whole.getChild("right_arm");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/river.py. Everything but the hind legs turns about the hips, so that it can sit up. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition whole = root.addOrReplaceChild("whole", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -6, -8, 8, 7, 11), PartPose.offset(0, 21, 3));
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-3, -3, -5, 6, 5, 6)
				.texOffs(38, 11).addBox(-2, -1, -7, 4, 3, 2)
				.texOffs(50, 11).addBox(-1, 0.9F, -7.1F, 2, 2, 1), PartPose.offset(0, -3.5F, -8));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(56, 11).addBox(-1, -1.5F, -0.5F, 2, 2, 1), PartPose.offset(2.6F, -2.6F, -0.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(56, 11).addBox(-1, -1.5F, -0.5F, 2, 2, 1), PartPose.offset(-2.6F, -2.6F, -0.5F));
		head.addOrReplaceChild("stick", CubeListBuilder.create()
				.texOffs(0, 28).addBox(-6, -0.5F, -0.5F, 12, 1, 1), PartPose.offsetAndRotation(0, 2, -6.8F, 0, 0.12F, 0.06F));
		whole.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 18).addBox(-3, 0, 0, 6, 1, 9), PartPose.offsetAndRotation(0, -1.5F, 2.5F, -0.2F, 0, 0));
		whole.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(30, 18).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(2.7F, 0, -6));
		whole.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror()
				.texOffs(30, 18).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(-2.7F, 0, -6));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(38, 18).addBox(-1.5F, 0, -2, 3, 3, 4), PartPose.offset(2.6F, 21, 3.5F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror()
				.texOffs(38, 18).addBox(-1.5F, 0, -2, 3, 3, 4), PartPose.offset(-2.6F, 21, 3.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		stick.visible = shown.high() > 0.5F;
		look(head, state);
		// The tail goes up slowly and comes down at once: the game sends the end of the warning as it lands.
		tail.xRot += 1.5F * shown.threat();
		if (state.isInWater) {
			float kick = Mth.sin(state.ageInTicks * 0.35F);
			head.xRot -= state.xRot * Mth.DEG_TO_RAD;
			tail.xRot += 0.2F + Mth.sin(state.ageInTicks * 0.25F) * 0.35F;
			leftArm.xRot += 1.3F;
			rightArm.xRot += 1.3F;
			leftLeg.xRot += 1.1F + kick * 0.5F;
			rightLeg.xRot += 1.1F - kick * 0.5F;
			return;
		}
		walk(state, 1, leftArm, rightArm, leftLeg, rightLeg);
		// It waddles.
		whole.zRot += Mth.sin(state.walkAnimationPos * 0.6662F) * 0.12F * state.walkAnimationSpeed;
		tail.yRot += Mth.sin(state.walkAnimationPos * 0.6662F) * 0.25F * state.walkAnimationSpeed;
		// Upright at the trunk, leaning on its tail, hands against the bark.
		float up = shown.low();
		whole.xRot -= 0.85F * up;
		tail.xRot += 0.95F * up;
		head.xRot += (0.6F + Mth.sin(state.ageInTicks * 1.1F) * 0.13F) * up;
		leftArm.xRot -= 0.8F * up;
		rightArm.xRot -= 0.8F * up;
		head.xRot += 0.4F * state.bite;
		// Flat on its belly with its chin down.
		whole.y += 2 * state.rest;
		head.y += 1.6F * state.rest;
		tail.xRot += 0.1F * state.rest;
		leftArm.y -= 2 * state.rest;
		rightArm.y -= 2 * state.rest;
		leftLeg.y += 1.9F * state.rest;
		rightLeg.y += 1.9F * state.rest;
		leftLeg.xRot -= 1.5F * state.rest;
		rightLeg.xRot -= 1.5F * state.rest;
	}
}
