package com.vailor.wilds.client.pets;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A long soft tube on short legs that bends in the middle: humped when it bounds, a ring when it sleeps. */
public class FerretModel extends PetModel {
	private final ModelPart whole;
	private final ModelPart chest;
	private final ModelPart hips;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public FerretModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		chest = whole.getChild("chest");
		hips = whole.getChild("hips");
		head = chest.getChild("head");
		tail = hips.getChild("tail");
		leftArm = chest.getChild("left_arm");
		rightArm = chest.getChild("right_arm");
		leftLeg = hips.getChild("left_leg");
		rightLeg = hips.getChild("right_leg");
	}

	/** Texture positions match art/pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.offset(0, 20.2F, 0.5F));
		PartDefinition chest = whole.addOrReplaceChild("chest", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -6, 4, 4, 7), PartPose.rotation(0.1F, 0, 0));
		PartDefinition hips = whole.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-2, -2.1F, 0, 4, 4, 6), PartPose.rotation(-0.12F, 0, 0));
		PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 11).addBox(-2, -2, -4, 4, 3, 4)
				.texOffs(16, 11).addBox(-1, -0.7F, -5.6F, 2, 2, 2), PartPose.offset(0, -1.2F, -5.6F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(24, 11).mirror(side < 0)
					.addBox(-1, -1, -0.5F, 2, 1, 1), PartPose.offsetAndRotation(side * 1.6F, -1.7F, -1, 0, 0, side * 0.25F));
			chest.addOrReplaceChild(name + "arm", CubeListBuilder.create().texOffs(30, 11).mirror(side < 0)
					.addBox(-0.5F, 0, -0.5F, 1, 3, 1), PartPose.offset(side * 1.4F, 1.3F, -4.4F));
			hips.addOrReplaceChild(name + "leg", CubeListBuilder.create().texOffs(34, 11).mirror(side < 0)
					.addBox(-0.5F, -0.4F, -1, 1, 3, 2), PartPose.offset(side * 1.6F, 1.6F, 4.6F));
		}
		hips.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 18).addBox(-1, -1, 0, 2, 2, 7), PartPose.offsetAndRotation(0, -1, 5.6F, -0.35F, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState lifted = new PetRenderState();
		lifted.onShoulder = true;
		PetRenderState dancing = new PetRenderState();
		dancing.posing = true;
		dancing.ageInTicks = 17;
		return Map.of("on a shoulder", lifted, "war dance", dancing);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		float speed = Math.min(1, state.walkAnimationSpeed);
		// It bounds: front feet together, hind feet together, the back humping in between.
		float bound = Mth.sin(state.walkAnimationPos * 0.9F) * speed;
		leftArm.xRot += bound * 1.1F;
		rightArm.xRot += Mth.sin(state.walkAnimationPos * 0.9F + 0.5F) * speed * 1.1F;
		leftLeg.xRot -= bound * 1.1F;
		rightLeg.xRot -= Mth.sin(state.walkAnimationPos * 0.9F + 0.5F) * speed * 1.1F;
		hump(0.25F * speed + 0.22F * bound);
		tail.yRot += Mth.sin(state.ageInTicks * 0.1F) * 0.15F;
		if (isPosing(state)) {
			dance(state.ageInTicks);
		} else if (isOnShoulder(state)) {
			lieAcross();
		} else if (state.rest > 0) {
			curl(state.rest);
		}
		if (isCarrying(state)) {
			head.xRot -= 0.15F;
		}
	}

	private void hump(float much) {
		whole.y -= 3.2F * much;
		chest.xRot += much;
		hips.xRot -= much;
		head.xRot -= much;
		leftArm.xRot -= much;
		rightArm.xRot -= much;
		leftLeg.xRot += much;
		rightLeg.xRot += much;
	}

	private void dance(float age) {
		float hop = Math.abs(Mth.sin(age * 0.5F));
		hump(0.55F);
		whole.y -= 2.5F * hop;
		whole.zRot += Mth.sin(age * 0.5F) * 0.25F;
		whole.yRot += Mth.sin(age * 0.25F) * 0.5F;
		head.xRot -= 0.35F;
		tail.xRot += 0.9F;
	}

	private void lieAcross() {
		whole.y += 1.8F;
		for (ModelPart leg : new ModelPart[] {leftArm, rightArm, leftLeg, rightLeg}) {
			leg.xRot = 0.9F;
		}
		tail.xRot -= 0.5F;
	}

	private void curl(float much) {
		whole.y += 1.7F * much;
		chest.yRot += 0.95F * much;
		hips.yRot -= 0.95F * much;
		head.yRot += 0.9F * much;
		head.y += 1.2F * much;
		tail.yRot -= 1.3F * much;
		tail.xRot += 0.35F * much;
		whole.z -= 2 * much;
		for (ModelPart leg : new ModelPart[] {leftArm, rightArm, leftLeg, rightLeg}) {
			leg.y -= 1.6F * much;
			leg.xRot *= 1 - much;
		}
	}

	/** Its mouth. */
	@Override
	public void toHand(PoseStack pose) {
		whole.translateAndRotate(pose);
		chest.translateAndRotate(pose);
		head.translateAndRotate(pose);
		pose.translate(0, 0.1F, -0.36F);
		pose.scale(0.6F, 0.6F, 0.6F);
	}
}
