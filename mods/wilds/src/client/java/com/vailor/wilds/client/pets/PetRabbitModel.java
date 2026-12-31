package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The rabbit of the game with ears that hang, or in a coat of wool. It hops as it goes. Texture positions match art/new_pets.py. */
public final class PetRabbitModel extends PetModel {
	private static final float SITS = -0.39F;

	private final ModelPart whole;
	private final ModelPart head;
	private final ModelPart wool;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;
	private final boolean lop;

	public PetRabbitModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		head = whole.getChild("head");
		wool = whole.getChild("wool");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		leftFront = whole.getChild("left_front_leg");
		rightFront = whole.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
		lop = leftEar.getInitialPose().zRot() < 0;
	}

	public static LayerDefinition createLop() {
		return create(true);
	}

	public static LayerDefinition createAngora() {
		return create(false);
	}

	private static LayerDefinition create(boolean lop) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition whole = root.addOrReplaceChild("whole", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -6, -9, 8, 6, 10), PartPose.offsetAndRotation(0, 23, 4, SITS, 0, 0));
		whole.addOrReplaceChild("puff", CubeListBuilder.create()
				.texOffs(40, 16).addBox(-1.5F, -1.5F, -1, 3, 3, 3), PartPose.offset(0, -4, 1.4F));
		CubeListBuilder fleece = CubeListBuilder.create();
		whole.addOrReplaceChild("wool", lop ? fleece : fleece.texOffs(0, 32).addBox(-5, -7.6F, -9.3F, 10, 8, 11), PartPose.ZERO);
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-2.5F, -3, -4, 5, 5, 5), PartPose.offsetAndRotation(0, -5.4F, -8.2F, -SITS, 0, 0));
		if (!lop) {
			// Cheeks and forehead of wool, which stay when it is brushed.
			head.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(20, 16).addBox(-3.5F, -3.8F, -1.8F, 7, 6, 3), PartPose.ZERO);
		}
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			CubeListBuilder ear = CubeListBuilder.create().mirror(side < 0);
			head.addOrReplaceChild(name + "ear", lop
					? ear.texOffs(36, 0).addBox(side > 0 ? 0 : -1, -0.6F, -1.5F, 1, 5, 3)
					: ear.texOffs(36, 0).addBox(-1, -5, -0.5F, 2, 5, 1).texOffs(44, 0).addBox(-1.5F, -5.6F, -0.4F, 3, 2, 1),
					lop ? PartPose.offsetAndRotation(side * 2.4F, -2.7F, -0.9F, 0.12F, 0, side * -0.16F)
							: PartPose.offsetAndRotation(side * 1.5F, -3, -0.6F, -0.1F, 0, side * 0.12F));
			whole.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().texOffs(52, 0).mirror(side < 0)
					.addBox(-1, -1, -1, 2, 4, 2), PartPose.offsetAndRotation(side * 2, 0.4F, -5.9F, -SITS, 0, 0));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().texOffs(44, 6).mirror(side < 0)
					.addBox(-1, 0, -5, 2, 1, 6), PartPose.offsetAndRotation(side * 3, 23, 4, 0, side * -0.39F, 0));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		PetRenderState lying = new PetRenderState();
		lying.lying = true;
		lying.rest = 1;
		poses.put("lying", lying);
		PetRenderState thumping = new PetRenderState();
		thumping.posing = true;
		poses.put("thumping", thumping);
		PetRenderState brushed = new PetRenderState();
		brushed.brushed = true;
		poses.put("brushed", brushed);
		return poses;
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		wool.visible = !(state instanceof PetRenderState pet && pet.brushed);
		if (state.isBaby) {
			head.xScale = head.yScale = head.zScale = 1.35F;
		}
		look(head, state);
		head.yRot *= 0.6F;
		// One hop after another: up and forward off the hind legs, down on the front ones.
		float speed = Math.min(1, state.walkAnimationSpeed * 1.6F);
		float turn = state.walkAnimationPos * 0.55F;
		float up = Math.abs(Mth.sin(turn)) * speed;
		float pitch = Mth.sin(turn * 2) * speed;
		whole.y -= 3 * up;
		leftHind.y -= 2.4F * up;
		rightHind.y -= 2.4F * up;
		whole.xRot -= 0.22F * pitch;
		head.xRot += 0.18F * pitch;
		leftHind.xRot += 0.9F * up;
		rightHind.xRot += 0.9F * up;
		leftFront.xRot -= 0.8F * pitch;
		rightFront.xRot -= 0.8F * pitch;
		float ears = lop ? 1 : 0.5F;
		leftEar.zRot -= 0.5F * up * ears;
		rightEar.zRot += 0.5F * up * ears;
		if (lop) {
			leftEar.xRot += 0.8F * up;
			rightEar.xRot += 0.8F * up;
		}
		// The nose is always at work, and now and then an ear turns.
		head.xRot += Mth.sin(state.ageInTicks * 0.9F) * 0.02F + 0.3F * state.bite;
		leftEar.xRot += Math.max(0, Mth.sin(state.ageInTicks * 0.05F + state.phase) - 0.85F) * 2 * ears;
		if (isPosing(state)) {
			// Upright, and one hind foot drums on the ground.
			whole.xRot -= 0.35F;
			head.xRot += 0.3F;
			leftFront.xRot += 0.35F;
			rightFront.xRot += 0.35F;
			rightHind.xRot -= Math.max(0, Mth.sin(state.ageInTicks * 0.7F)) * 0.6F;
			return;
		}
		if (state instanceof PetRenderState pet && pet.lying) {
			float much = state.rest;
			whole.xRot += 0.33F * much;
			whole.y += 0.9F * much;
			head.y += 2 * much;
			head.z += 0.6F * much;
			leftFront.xRot -= 1.4F * much;
			rightFront.xRot -= 1.4F * much;
			leftFront.y -= 0.3F * much;
			rightFront.y -= 0.3F * much;
			if (!lop) {
				leftEar.xRot -= 1.1F * much;
				rightEar.xRot -= 1.1F * much;
			}
		} else {
			head.y += 0.8F * state.rest;
			if (!lop) {
				// Laid back, also because a hutch has a low roof.
				leftEar.xRot -= 0.9F * state.rest;
				rightEar.xRot -= 0.9F * state.rest;
			}
		}
	}
}
