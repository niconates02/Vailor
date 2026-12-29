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

/** A ball with ears. With its cheeks full it is wider in front than anywhere else. */
public final class HamsterModel extends PetModel {
	private final ModelPart whole;
	private final ModelPart head;
	private final ModelPart leftCheek;
	private final ModelPart rightCheek;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public HamsterModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		head = whole.getChild("head");
		leftCheek = head.getChild("left_cheek");
		rightCheek = head.getChild("right_cheek");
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
				.texOffs(0, 0).addBox(-2, -3.4F, -4, 4, 4, 5)
				.texOffs(50, 0).addBox(-0.5F, -1, 0.8F, 1, 1, 1), PartPose.offset(0, 22.7F, 2));
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(18, 0).addBox(-2, -1.8F, -2.6F, 4, 3, 3), PartPose.offset(0, -1.4F, -3.8F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(40, 0).mirror(side < 0)
					.addBox(-1, -1, -0.5F, 2, 1, 1), PartPose.offsetAndRotation(side * 1.4F, -1.6F, -0.5F, 0, side * -0.3F, side * 0.4F));
			head.addOrReplaceChild(name + "cheek", CubeListBuilder.create().texOffs(32, 0).mirror(side < 0)
					.addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(side * 2, 0.4F, -0.9F));
			whole.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().texOffs(46, 0).mirror(side < 0)
					.addBox(-0.5F, 0, -0.8F, 1, 1, 1), PartPose.offset(side * 1.2F, 0.3F, -3.4F));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().texOffs(46, 0).mirror(side < 0)
					.addBox(-0.5F, 0, -0.8F, 1, 1, 1), PartPose.offset(side * 1.3F, 23, 2));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState stuffed = new PetRenderState();
		stuffed.stuffed = true;
		PetRenderState begging = new PetRenderState();
		begging.posing = true;
		return Map.of("full cheeks", stuffed, "begging", begging);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		PetRenderState pet = state instanceof PetRenderState of ? of : null;
		boolean stuffed = pet != null && pet.stuffed;
		leftCheek.visible = stuffed;
		rightCheek.visible = stuffed;
		look(head, state);
		head.yRot *= 0.6F;
		head.xRot += Mth.sin(state.ageInTicks * 0.9F) * 0.03F + 0.25F * state.bite;
		if (pet != null && pet.inWheel) {
			float step = Mth.sin(state.ageInTicks * 1.6F);
			leftFront.xRot += step;
			rightFront.xRot -= step;
			leftHind.xRot -= step;
			rightHind.xRot += step;
			whole.y -= Math.abs(step) * 0.4F;
			return;
		}
		walk(state, 1.6F, leftFront, rightFront, leftHind, rightHind);
		if (isPosing(state)) {
			whole.xRot -= 1.05F;
			head.xRot += 0.85F;
			leftFront.xRot += 1.6F + Mth.sin(state.ageInTicks * 0.7F) * 0.25F;
			rightFront.xRot += 1.6F - Mth.sin(state.ageInTicks * 0.7F) * 0.25F;
			return;
		}
		whole.y += 0.7F * state.rest;
		head.y += 0.8F * state.rest;
		head.z += 0.9F * state.rest;
		head.xRot += 0.2F * state.rest;
	}
}
