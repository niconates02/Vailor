package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A loaf on tiny feet. For a carrot it stretches up at the front. */
public final class GuineaPigModel extends PetModel {
	private final ModelPart whole;
	private final ModelPart head;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public GuineaPigModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		head = whole.getChild("head");
		leftFront = whole.getChild("left_front_leg");
		rightFront = whole.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition whole = root.addOrReplaceChild("whole", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -4.4F, -6.5F, 5, 5, 8), PartPose.offset(0, 22.6F, 3));
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(26, 0).addBox(-2, -2, -3.4F, 4, 4, 4)
				.texOffs(54, 0).addBox(-1, -2.7F, -1.6F, 2, 1, 2), PartPose.offset(0, -1.8F, -6.4F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(42, 0).mirror(side < 0)
					.addBox(side > 0 ? 0 : -2, -0.5F, -0.5F, 2, 1, 1), PartPose.offsetAndRotation(side * 1.7F, -1.4F, -0.8F, 0, 0, side * 0.5F));
			whole.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().texOffs(48, 0).mirror(side < 0)
					.addBox(-0.5F, 0, -1.2F, 1, 1, 2), PartPose.offset(side * 1.5F, 0.4F, -5));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().texOffs(48, 0).mirror(side < 0)
					.addBox(-0.5F, 0, -1.2F, 1, 1, 2), PartPose.offset(side * 1.5F, 23, 3));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState begging = new PetRenderState();
		begging.posing = true;
		return Map.of("begging", begging);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		head.yRot *= 0.6F;
		walk(state, 1.6F, leftFront, rightFront, leftHind, rightHind);
		whole.y -= Math.abs(Mth.sin(state.walkAnimationPos * 0.9F)) * 0.6F * Math.min(1, state.walkAnimationSpeed);
		// The nose is always at work.
		head.xRot += Mth.sin(state.ageInTicks * 0.9F) * 0.025F + 0.25F * state.bite;
		if (isPosing(state)) {
			whole.xRot -= 0.62F + Mth.sin(state.ageInTicks * 0.6F) * 0.05F;
			head.xRot += 0.35F;
			leftFront.xRot += 0.9F;
			rightFront.xRot += 0.9F;
			return;
		}
		whole.y += 0.8F * state.rest;
		head.y += 0.7F * state.rest;
		head.z += 0.8F * state.rest;
	}
}
