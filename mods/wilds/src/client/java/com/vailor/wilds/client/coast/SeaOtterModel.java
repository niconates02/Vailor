package com.vailor.wilds.client.coast;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Broader than the river otter and close to the ground, with flat hind feet that point backwards. Everything hangs on one part, so it can lie on its back. */
public class SeaOtterModel extends AnimalModel {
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
	private final ModelPart shell;
	private final ModelPart[] fluff;

	public SeaOtterModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		chest = whole.getChild("chest");
		hips = whole.getChild("hips");
		head = whole.getChild("head");
		tail = whole.getChild("tail");
		tailTip = tail.getChild("tip");
		leftArm = whole.getChild("left_arm");
		rightArm = whole.getChild("right_arm");
		leftLeg = whole.getChild("left_leg");
		rightLeg = whole.getChild("right_leg");
		shell = whole.getChild("shell");
		fluff = new ModelPart[] {chest.getChild("fluff"), hips.getChild("fluff"), head.getChild("fluff")};
	}

	/** Texture positions match art/coast.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.offset(0, 20, 0));
		// Chest and hips slope away from each other, which arches the back.
		PartDefinition chest = whole.addOrReplaceChild("chest", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -2.4F, -7, 6, 4, 8), PartPose.rotation(0.12F, 0, 0));
		PartDefinition hips = whole.addOrReplaceChild("hips", CubeListBuilder.create()
				.texOffs(28, 0).addBox(-3.5F, -2.6F, 0, 7, 5, 7), PartPose.rotation(-0.16F, 0, 0));
		PartDefinition head = whole.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-3.5F, -2, -5, 7, 4, 5)
				.texOffs(24, 12).addBox(-2.5F, 0, -6.5F, 5, 2, 2), PartPose.offset(0, -0.6F, -6.3F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(38, 12).addBox(-0.4F, 0, 0, 1, 1, 1), PartPose.offset(3.5F, -1, -2));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(38, 12).addBox(-0.6F, 0, 0, 1, 1, 1), PartPose.offset(-3.5F, -1, -2));
		// The loose coat of a pup.
		CubeDeformation loose = new CubeDeformation(0.4F);
		chest.addOrReplaceChild("fluff", CubeListBuilder.create()
				.texOffs(0, 35).addBox(-3, -2.4F, -7, 6, 4, 8, loose), PartPose.ZERO);
		hips.addOrReplaceChild("fluff", CubeListBuilder.create()
				.texOffs(28, 35).addBox(-3.5F, -2.6F, 0, 7, 5, 7, loose), PartPose.ZERO);
		head.addOrReplaceChild("fluff", CubeListBuilder.create()
				.texOffs(0, 47).addBox(-3.5F, -2, -5, 7, 4, 5, new CubeDeformation(0.25F)), PartPose.ZERO);
		whole.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(44, 12).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(2.1F, 1, -4.5F));
		whole.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror()
				.texOffs(44, 12).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(-2.1F, 1, -4.5F));
		whole.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(24, 18).addBox(-2, 0, 0, 4, 1, 5), PartPose.offsetAndRotation(2.8F, 3, 3.5F, 0, 0.35F, 0));
		whole.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror()
				.texOffs(24, 18).addBox(-2, 0, 0, 4, 1, 5), PartPose.offsetAndRotation(-2.8F, 3, 3.5F, 0, -0.35F, 0));
		PartDefinition tail = whole.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 24).addBox(-2.5F, -1, 0, 5, 2, 8), PartPose.offsetAndRotation(0, 0.4F, 5.8F, -0.06F, 0, 0));
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(26, 24).addBox(-2, -1, 0, 4, 2, 6, new CubeDeformation(-0.1F)), PartPose.offset(0, 0, 7.5F));
		whole.addOrReplaceChild("shell", CubeListBuilder.create()
				.texOffs(46, 24).addBox(-2, 0, -2, 4, 2, 4), PartPose.offset(0, 1.5F, -1.5F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		for (ModelPart part : fluff) {
			part.visible = state.isBaby;
		}
		if (state.isBaby) {
			// A ball of fluff with a big head.
			head.xScale = head.yScale = head.zScale = 1.25F;
			head.y -= 0.5F;
			chest.xScale = 1.2F;
			chest.yScale = 1.15F;
			hips.xScale = hips.yScale = 1.15F;
			hips.zScale = 0.9F;
			tail.z -= 0.6F;
		}
		float floating = state instanceof CoastRenderState coast ? coast.floating : 0;
		shell.visible = floating > 0.5F && state instanceof CoastRenderState coast && coast.shell;
		float upright = 1 - floating;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * upright * (state.isInWater ? 0 : 1);
		head.yRot += state.yRot * Mth.DEG_TO_RAD * upright;
		if (floating > 0) {
			floatOnBack(state, floating);
		} else if (state.isInWater) {
			float wave = Mth.sin(state.ageInTicks * 0.4F) * 0.2F;
			whole.xRot += wave * 0.4F;
			head.xRot -= wave * 0.4F;
			tail.xRot += 0.15F - wave * 1.2F;
			tailTip.xRot -= wave * 1.4F;
			leftArm.xRot += 1.3F;
			rightArm.xRot += 1.3F;
			// Up and down together, like the flukes of a whale.
			leftLeg.xRot -= wave * 2;
			rightLeg.xRot -= wave * 2;
			leftLeg.yRot -= 0.2F;
			rightLeg.yRot += 0.2F;
			leftLeg.y -= 0.8F;
			rightLeg.y -= 0.8F;
		} else {
			// On land it waddles.
			float step = Mth.cos(state.walkAnimationPos * 0.6662F) * state.walkAnimationSpeed;
			leftArm.xRot += 0.7F * step;
			rightArm.xRot -= 0.7F * step;
			leftLeg.z += 1.4F * step;
			rightLeg.z -= 1.4F * step;
			// The heel lifts, never the flat of the foot into the ground.
			leftLeg.xRot += 0.4F * Math.max(0, step);
			rightLeg.xRot += 0.4F * Math.max(0, -step);
			whole.zRot += step * 0.08F;
			float idle = Mth.sin(state.ageInTicks * 0.08F + state.phase);
			tail.yRot += 0.42F * idle;
			tailTip.yRot += 0.4F * idle;
			whole.y += 1.4F * state.rest;
			for (ModelPart limb : new ModelPart[] {leftArm, rightArm, leftLeg, rightLeg}) {
				limb.y -= 1.4F * state.rest;
			}
			head.xRot += 0.1F * state.rest + 0.35F * state.bite;
			head.y += 0.3F * state.rest;
			tail.y -= 0.8F * state.rest;
		}
	}

	/** {@code bite} knocks the shell with its paws. */
	private void floatOnBack(AnimalRenderState state, float floating) {
		float bob = Mth.sin(state.ageInTicks * 0.09F + state.phase);
		whole.zRot += (Mth.PI + bob * 0.06F) * floating;
		whole.y += 0.4F * bob * floating;
		// The back lies straight in the water.
		chest.xRot *= 1 - floating;
		hips.xRot *= 1 - floating;
		// Chin on its chest, looking at its toes.
		head.xRot += 1.8F * floating;
		head.yRot += bob * 0.12F * floating;
		head.y += 0.5F * floating;
		head.z -= 1.2F * floating;
		leftArm.xRot += (1 - 0.6F * state.bite) * floating;
		rightArm.xRot += (1 - 0.6F * state.bite) * floating;
		leftArm.zRot += 0.75F * floating;
		rightArm.zRot -= 0.75F * floating;
		leftLeg.xRot -= (0.65F + bob * 0.1F) * floating;
		rightLeg.xRot -= (0.65F - bob * 0.1F) * floating;
		leftLeg.y -= 0.8F * floating;
		rightLeg.y -= 0.8F * floating;
		tail.xRot += 0.1F * floating;
		tailTip.yRot += bob * 0.25F * floating;
		tail.yRot += bob * 0.25F * floating;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("floating", CoastRenderState.posing(s -> s.floating = 1));
		poses.put("floating with a shell", CoastRenderState.posing(s -> { s.floating = 1; s.shell = true; }));
		return poses;
	}
}
