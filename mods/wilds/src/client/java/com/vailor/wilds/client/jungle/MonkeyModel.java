package com.vailor.wilds.client.jungle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import com.vailor.wilds.client.pets.PetRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Long arms, a pale face in a dark hood, and a tail that curls up behind it like a question mark. */
public class MonkeyModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tailMiddle;
	private final ModelPart tailTip;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public MonkeyModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		tail = body.getChild("tail");
		tailMiddle = tail.getChild("tail_middle");
		tailTip = tailMiddle.getChild("tail_tip");
		leftArm = root.getChild("left_arm");
		rightArm = root.getChild("right_arm");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -4, -9, 5, 5, 5)
				.texOffs(0, 44).addBox(-2, -3.7F, -4, 4, 4, 5), PartPose.offsetAndRotation(0, 16.5F, 4, -0.38F, 0, 0));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 34).addBox(-1, -1, 0, 2, 2, 7), PartPose.offsetAndRotation(0, -2.5F, 0.5F, 0.9F, 0, 0));
		PartDefinition middle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
				.texOffs(18, 34).addBox(-1, -1, 0, 2, 2, 6), PartPose.offsetAndRotation(0, 0, 6.5F, 0.55F, 0, 0));
		middle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
				.texOffs(34, 34).addBox(-1, -1, 0, 2, 2, 5), PartPose.offsetAndRotation(0, 0, 5.5F, 1.35F, 0, 0));

		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(30, 0).addBox(-3, -4, -4, 6, 5, 5)
				.texOffs(30, 11).addBox(-1.5F, -1.2F, -5.3F, 3, 2, 2)
				.texOffs(42, 11).addBox(2.6F, -3, -2, 2, 2, 1)
				.texOffs(42, 11).mirror().addBox(-4.6F, -3, -2, 2, 2, 1), PartPose.offset(0, 10.5F, -4.5F));

		arm(root, "left_arm", 3, false);
		arm(root, "right_arm", -3, true);
		leg(root, "left_leg", 2.4F, false);
		leg(root, "right_leg", -2.4F, true);
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void arm(PartDefinition root, String name, float x, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(0, 16).addBox(-1, -1, -1, 2, 11, 2)
				.texOffs(8, 16).addBox(-1, 10, -2, 2, 2, 3), PartPose.offset(x, 12, -2.5F));
	}

	private static void leg(PartDefinition root, String name, float x, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(20, 16).addBox(-1, -1, -2, 2, 5, 3)
				.texOffs(20, 24).addBox(-1, 4, -1, 2, 3, 2)
				.texOffs(30, 18).addBox(-1, 7, -3, 2, 1, 4), PartPose.offset(x, 16, 4));
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState asleep = new PetRenderState();
		asleep.lying = true;
		asleep.rest = 1;
		return Map.of("asleep", asleep);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		tail.yRot += Mth.sin(state.ageInTicks * 0.06F) * 0.25F;
		tailTip.xRot += Mth.sin(state.ageInTicks * 0.09F) * 0.2F;
		if (isPosing(state)) {
			climb(state);
			return;
		}
		walk(state, 1.1F, leftArm, rightArm, leftLeg, rightLeg);
		if (state instanceof PetRenderState pet && pet.lying) {
			curl(state.rest);
			return;
		}
		float sit = isOnShoulder(state) ? 1 : state.rest;
		body.xRot -= 0.75F * sit;
		body.y += 5.5F * sit;
		body.z -= 1.5F * sit;
		head.y += 3.2F * sit;
		head.z += 4 * sit;
		leftArm.y += 2.5F * sit;
		rightArm.y += 2.5F * sit;
		leftArm.z += 2.5F * sit;
		rightArm.z += 2.5F * sit;
		leftArm.xRot -= 0.45F * sit;
		rightArm.xRot -= 0.45F * sit;
		leftLeg.y += 6 * sit;
		rightLeg.y += 6 * sit;
		leftLeg.xRot -= 1.35F * sit;
		rightLeg.xRot -= 1.35F * sit;
		leftLeg.yRot -= 0.35F * sit;
		rightLeg.yRot += 0.35F * sit;
		// On the ground it curls up behind, on a shoulder it hangs down.
		tail.xRot += (isOnShoulder(state) ? -0.7F : 0.45F) * sit;
		if (isCarrying(state)) {
			// Held in front, and up to the mouth for a bite.
			rightArm.xRot = -1 - 0.9F * state.bite;
			rightArm.yRot = -0.35F;
		} else {
			rightArm.xRot -= 1.5F * state.bite;
		}
	}

	/** On its belly, limbs folded under it, the face turned to its flank and the tail round it all. */
	private void curl(float much) {
		body.xRot = Mth.lerp(much, body.xRot, 0);
		body.y += 6.5F * much;
		body.z -= 0.5F * much;
		head.y += 12 * much;
		head.x += 4.5F * much;
		head.z += 1.5F * much;
		head.xRot = 0.1F * much;
		head.yRot = -2.3F * much;
		for (ModelPart part : new ModelPart[] {body, head, leftArm, rightArm, leftLeg, rightLeg}) {
			part.x -= 1.5F * much;
		}
		leftArm.y += 10.3F * much;
		rightArm.y += 10.3F * much;
		leftArm.x -= 0.8F * much;
		rightArm.x += 0.8F * much;
		leftArm.z -= 3 * much;
		rightArm.z -= 3 * much;
		leftArm.xRot = rightArm.xRot = 1.5F * much;
		leftLeg.y += 6 * much;
		rightLeg.y += 6 * much;
		leftLeg.xRot = rightLeg.xRot = -1.5F * much;
		tail.y += 2.5F * much;
		tail.xRot = Mth.lerp(much, tail.xRot, 0);
		tail.yRot = 1.3F * much;
		tailMiddle.xRot = Mth.lerp(much, tailMiddle.xRot, 0);
		tailMiddle.yRot = 1 * much;
		tailTip.xRot = Mth.lerp(much, tailTip.xRot, 0);
		tailTip.yRot = 0.8F * much;
	}

	/** Upright against a trunk, reaching hand over hand. */
	private void climb(AnimalRenderState state) {
		float reach = Mth.sin(state.ageInTicks * 0.45F) * Math.min(1, 0.25F + state.walkAnimationSpeed);
		body.xRot = -1.45F;
		body.y = 19;
		body.z = -1;
		head.y = 9.5F;
		head.z = 0;
		head.xRot -= 0.35F;
		for (ModelPart arm : new ModelPart[] {leftArm, rightArm}) {
			arm.y = 11;
			arm.z = -2;
		}
		leftArm.xRot = -2.3F + 0.5F * reach;
		rightArm.xRot = isCarrying(state) ? -1 - 0.9F * state.bite : -2.3F - 0.5F * reach;
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.y = 18;
			leg.z = -1;
		}
		leftLeg.xRot = -0.9F - 0.4F * reach;
		rightLeg.xRot = -0.9F + 0.4F * reach;
		leftLeg.yRot = -0.3F;
		rightLeg.yRot = 0.3F;
		tail.xRot += 0.5F;
	}

	@Override
	public void toHand(PoseStack pose) {
		rightArm.translateAndRotate(pose);
		pose.translate(0, 0.75F, -0.05F);
	}
}
