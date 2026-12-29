package com.vailor.wilds.client.river;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Long, low and bendy, with a flat head and a tail as thick as its hips. Everything hangs on one part, so it can roll over. */
public class OtterModel extends PetModel {
	private final ModelPart whole;
	private final ModelPart chest;
	private final ModelPart hips;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public OtterModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		chest = whole.getChild("chest");
		hips = whole.getChild("hips");
		head = chest.getChild("head");
		leftArm = chest.getChild("left_arm");
		rightArm = chest.getChild("right_arm");
		leftLeg = hips.getChild("left_leg");
		rightLeg = hips.getChild("right_leg");
		tail = hips.getChild("tail");
		tailTip = tail.getChild("tip");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.offset(0, 19.5F, 0));
		PartDefinition chest = whole.addOrReplaceChild("chest", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -2, -7, 5, 4, 8), PartPose.ZERO);
		PartDefinition hips = whole.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(26, 0).addBox(-3, -2.5F, 0, 6, 5, 7), PartPose.ZERO);
		PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-2.5F, -2, -5, 5, 4, 5)
				.texOffs(20, 12).addBox(-1.5F, 0, -7, 3, 2, 2)
				.texOffs(30, 12).addBox(-0.5F, -0.5F, -7.3F, 1, 1, 1), PartPose.offset(0, -1, -6.5F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(34, 12).addBox(-0.5F, -1, -0.5F, 1, 1, 1), PartPose.offset(2.6F, -1, -1.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(34, 12).addBox(-0.5F, -1, -0.5F, 1, 1, 1), PartPose.offset(-2.6F, -1, -1.5F));
		chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(38, 12).addBox(-1, 0, -1, 2, 4, 2)
				.texOffs(46, 12).addBox(-1, 3.5F, -2, 2, 1, 1), PartPose.offset(1.9F, 0.5F, -4.5F));
		chest.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror()
				.texOffs(38, 12).addBox(-1, 0, -1, 2, 4, 2)
				.texOffs(46, 12).addBox(-1, 3.5F, -2, 2, 1, 1), PartPose.offset(-1.9F, 0.5F, -4.5F));
		hips.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(0, 21).addBox(-1, 0, -1.5F, 2, 4, 3)
				.texOffs(10, 21).addBox(-1.5F, 3.5F, -3, 3, 1, 3, new CubeDeformation(-0.05F)), PartPose.offset(2.3F, 0.5F, 5));
		hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror()
				.texOffs(0, 21).addBox(-1, 0, -1.5F, 2, 4, 3)
				.texOffs(10, 21).addBox(-1.5F, 3.5F, -3, 3, 1, 3, new CubeDeformation(-0.05F)), PartPose.offset(-2.3F, 0.5F, 5));
		PartDefinition tail = hips.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(24, 21).addBox(-1.5F, -1.5F, 0, 3, 3, 6), PartPose.offsetAndRotation(0, -0.3F, 6.5F, -0.3F, 0, 0));
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(42, 21).addBox(-1, -1, 0, 2, 2, 6), PartPose.offsetAndRotation(0, 0, 5.5F, 0.15F, 0, 0));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (isPosing(state)) {
			floatOnBack(state);
			return;
		}
		look(head, state);
		if (state.isInWater) {
			// Arms tucked in; the body and tail do the swimming.
			float wave = Mth.sin(state.ageInTicks * 0.4F) * 0.2F;
			head.xRot -= state.xRot * Mth.DEG_TO_RAD;
			chest.xRot += wave * 0.6F;
			hips.xRot -= wave;
			tail.xRot += 0.3F - wave * 1.4F;
			tailTip.xRot -= wave * 1.8F;
			leftArm.xRot += 1.4F;
			rightArm.xRot += 1.4F;
			leftLeg.xRot += 1.2F + wave * 2;
			rightLeg.xRot += 1.2F - wave * 2;
			return;
		}
		// On land it lopes: the back arches as the feet come together.
		float lope = Mth.sin(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed;
		whole.y -= Math.abs(lope) * 1.5F;
		chest.xRot += 0.35F * lope;
		hips.xRot -= 0.35F * lope;
		head.xRot -= 0.35F * lope;
		leftArm.xRot -= lope * 1.1F;
		rightArm.xRot -= lope * 0.8F;
		leftLeg.xRot += lope * 1.1F;
		rightLeg.xRot += lope * 0.8F;
		tail.yRot += Mth.sin(state.ageInTicks * 0.08F) * 0.2F;
		tailTip.yRot += Mth.sin(state.ageInTicks * 0.08F - 1) * 0.25F;
		sitUp(state, isOnShoulder(state) ? 0.4F : state.rest);
		head.xRot += 0.4F * state.bite;
	}

	/** Upright on its haunches, paws together, like someone waiting for news. */
	private void sitUp(AnimalRenderState state, float sit) {
		whole.y += 0.5F * sit;
		hips.xRot -= 0.5F * sit;
		chest.xRot -= 1.1F * sit;
		chest.y -= 0.8F * sit;
		chest.z += 0.8F * sit;
		head.xRot += 1.1F * sit;
		head.z -= 0.8F * sit;
		leftArm.xRot += 0.5F * sit;
		rightArm.xRot += 0.5F * sit;
		leftLeg.y -= 2.6F * sit;
		rightLeg.y -= 2.6F * sit;
		leftLeg.xRot += 0.35F * sit;
		rightLeg.xRot += 0.35F * sit;
		tail.xRot += 0.6F * sit;
	}

	private void floatOnBack(AnimalRenderState state) {
		float bob = Mth.sin(state.ageInTicks * 0.09F);
		whole.zRot = Mth.PI + bob * 0.07F;
		whole.y += 0.4F * bob;
		// Chin on its chest, looking at its toes.
		head.xRot = 0.75F;
		head.yRot = bob * 0.15F;
		chest.xRot = 0.12F;
		hips.xRot = -0.12F;
		float paws = 0.5F * state.bite;
		leftArm.xRot = -0.9F + paws;
		rightArm.xRot = -0.9F + paws;
		leftArm.zRot = 0.55F;
		rightArm.zRot = -0.55F;
		leftLeg.xRot = 0.7F + bob * 0.15F;
		rightLeg.xRot = 0.7F - bob * 0.15F;
		leftLeg.zRot = -0.3F;
		rightLeg.zRot = 0.3F;
		tail.xRot = 0.1F;
		tail.yRot = bob * 0.3F;
	}

	/** Carries things in its mouth, not its paws. */
	@Override
	public void toHand(PoseStack pose) {
		whole.translateAndRotate(pose);
		chest.translateAndRotate(pose);
		head.translateAndRotate(pose);
		pose.translate(0, 0.16F, -0.42F);
	}
}
