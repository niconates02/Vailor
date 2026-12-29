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

/** A leaf with a curled tail and eyes that look two ways at once. It rocks before it dares each step. */
public final class ChameleonModel extends PetModel {
	private final ModelPart whole;
	private final ModelPart head;
	private final ModelPart leftEye;
	private final ModelPart rightEye;
	private final ModelPart[] tail = new ModelPart[6];
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public ChameleonModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		head = whole.getChild("head");
		leftEye = head.getChild("left_eye");
		rightEye = head.getChild("right_eye");
		ModelPart part = whole;
		for (int i = 0; i < tail.length; i++) {
			part = part.getChild("tail" + i);
			tail[i] = part;
		}
		leftFront = whole.getChild("left_front_leg");
		rightFront = whole.getChild("right_front_leg");
		leftHind = whole.getChild("left_hind_leg");
		rightHind = whole.getChild("right_hind_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -3, -4, 3, 5, 8)
				.texOffs(22, 0).addBox(0, -5, -4, 0, 2, 8), PartPose.offset(0, 19, 0));
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 13).addBox(-1.5F, -2, -4, 3, 4, 4)
				.texOffs(14, 13).addBox(-1, -4, -2.5F, 2, 2, 3)
				.texOffs(30, 13).addBox(-1, -0.4F, -5.6F, 2, 2, 2), PartPose.offset(0, -1, -3.8F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "eye", CubeListBuilder.create().texOffs(24, 13).mirror(side < 0)
					.addBox(side > 0 ? 0 : -1, -1, -1, 1, 2, 2), PartPose.offset(side * 1.4F, -0.4F, -2.4F));
			for (int end = -1; end <= 1; end += 2) {
				whole.addOrReplaceChild(name + (end < 0 ? "front_leg" : "hind_leg"), CubeListBuilder.create()
						.texOffs(38, 13).mirror(side < 0).addBox(-0.5F, 0, -0.5F, 1, 4, 1)
						.texOffs(20, 21).mirror(side < 0).addBox(-1, 3.2F, -1.2F, 2, 1, 2),
						PartPose.offsetAndRotation(side * 1.3F, 1.2F, end * 2.7F, 0, 0, side * -0.45F));
			}
		}
		PartDefinition tail = whole.addOrReplaceChild("tail0", CubeListBuilder.create()
				.texOffs(0, 21).addBox(-1, -1, 0, 2, 2, 4), PartPose.offsetAndRotation(0, -0.6F, 3.6F, -0.15F, 0, 0));
		for (int i = 1; i < 6; i++) {
			tail = tail.addOrReplaceChild("tail" + i, CubeListBuilder.create()
					.texOffs(12, 21).addBox(-0.5F, -1, 0, 1, 2, 3), PartPose.offsetAndRotation(0, 0, i == 1 ? 3.6F : 2.5F, -0.55F - 0.13F * i, 0, 0));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState lifted = new PetRenderState();
		lifted.onShoulder = true;
		return Map.of("on a shoulder", lifted);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		head.yRot *= 0.6F;
		// Each eye on business of its own, in little jerks.
		leftEye.yRot += jerk(state.ageInTicks, 23) * 0.6F;
		leftEye.xRot += jerk(state.ageInTicks + 9, 31) * 0.5F;
		rightEye.yRot += jerk(state.ageInTicks + 40, 29) * 0.6F;
		rightEye.xRot += jerk(state.ageInTicks + 70, 19) * 0.5F;
		float speed = Math.min(1, state.walkAnimationSpeed * 3);
		walk(state, 2.5F, leftFront, rightFront, leftHind, rightHind);
		whole.z += Mth.sin(state.ageInTicks * 0.45F) * 0.7F * speed;
		if (isOnShoulder(state)) {
			whole.y += 1;
			for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
				leg.zRot *= 2;
			}
		}
		for (int i = 1; i < tail.length; i++) {
			tail[i].xRot += Mth.sin(state.ageInTicks * 0.05F) * 0.05F - 0.12F * state.rest;
		}
		head.xRot += 0.25F * state.rest;
		whole.y += 1.8F * state.rest;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y -= 1.5F * state.rest;
		}
	}

	/** A new value from -1 to 1 every so many ticks. */
	private static float jerk(float age, int every) {
		return Mth.sin(Mth.floor(age / every) * 12.9898F);
	}
}
