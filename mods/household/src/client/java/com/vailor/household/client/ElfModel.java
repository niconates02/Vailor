package com.vailor.household.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.household.HouseholdMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * Nine plain boxes: an old, stooped little person with long arms and long ears. Everything else is painted.
 * What it wears is one more box, and its pack two more, on the same bones: one class moves all.
 */
class ElfModel extends EntityModel<ElfRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(HouseholdMod.id("elf"), "main");
	static final ModelLayerLocation CLOTH_LAYER = new ModelLayerLocation(HouseholdMod.id("elf"), "cloth");
	static final ModelLayerLocation SHACKLES_LAYER = new ModelLayerLocation(HouseholdMod.id("elf"), "shackles");
	static final ModelLayerLocation PACK_LAYER = new ModelLayerLocation(HouseholdMod.id("elf"), "pack");
	static final ModelLayerLocation HAIR_LAYER = new ModelLayerLocation(HouseholdMod.id("elf"), "hair");
	static final float ANKLES = 3.3F;
	private static final float HIPS = 19;
	/** As player legs swing, only quicker, for they are short. */
	private static final float STEP = 1.3F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightEar;
	private final ModelPart leftEar;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	final ModelPart rightLeg;
	final ModelPart leftLeg;

	ElfModel(ModelPart root) {
		// An ear is a sheet with an inside and an outside. Without culling the two would flicker.
		super(root, RenderTypes::entityCutoutCull);
		body = root.getChild("body");
		head = body.getChild("head");
		rightEar = head.getChild("right_ear");
		leftEar = head.getChild("left_ear");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	static LayerDefinition createLayer() {
		// Its bones are a pixel thick, and it has little on them.
		CubeDeformation thin = new CubeDeformation(0.15F, 0, 0.15F), narrow = new CubeDeformation(-0.25F, 0, -0.25F), ear = new CubeDeformation(-0.75F, -0.45F, 0);
		CubeListBuilder head = CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -7, -4, 5, 7, 5, narrow)
				.texOffs(20, 0).addBox(-0.5F, -4, -5.75F, 1, 3, 2);
		return bones(head,
				CubeListBuilder.create().texOffs(26, 0).addBox(-6.25F, -2, 0, 7, 4, 0, ear), CubeListBuilder.create().texOffs(26, 4).addBox(-0.75F, -2, 0, 7, 4, 0, ear),
				CubeListBuilder.create().texOffs(0, 12).addBox(-1.5F, -5, -1, 3, 5, 2),
				CubeListBuilder.create().texOffs(12, 12).addBox(-0.5F, -1, -0.5F, 1, 7, 1, thin), CubeListBuilder.create().texOffs(12, 12).mirror().addBox(-0.5F, -1, -0.5F, 1, 7, 1, thin),
				CubeListBuilder.create().texOffs(20, 12).addBox(-0.5F, 0, -0.5F, 1, 5, 1, thin), CubeListBuilder.create().texOffs(20, 12).mirror().addBox(-0.5F, 0, -0.5F, 1, 5, 1, thin));
	}

	static LayerDefinition createClothLayer() {
		CubeListBuilder none = CubeListBuilder.create();
		return bones(none, none, none, CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -5, -1, 3, 6, 2, new CubeDeformation(0.15F)), none, none, none, none);
	}

	/** A little sack on its back with a blanket rolled up on top. */
	static LayerDefinition createPackLayer() {
		CubeListBuilder none = CubeListBuilder.create();
		return bones(none, none, none, CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -4.2F, 1.2F, 3, 3, 2).texOffs(0, 6).addBox(-2, -5.3F, 1.4F, 4, 1, 1, new CubeDeformation(0.1F)), none, none, none, none);
	}

	/** Close about its head, and a crest on top. The picture says which of it is there. */
	static LayerDefinition createHairLayer() {
		CubeListBuilder none = CubeListBuilder.create();
		return bones(CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -7, -4, 5, 7, 5, new CubeDeformation(0.1F, 0.35F, 0.1F)).texOffs(20, 0).addBox(0, -10, -4, 0, 3, 5),
				none, none, none, none, none, none, none);
	}

	static LayerDefinition bones(CubeListBuilder head, CubeListBuilder rightEar, CubeListBuilder leftEar, CubeListBuilder body,
			CubeListBuilder rightArm, CubeListBuilder leftArm, CubeListBuilder rightLeg, CubeListBuilder leftLeg) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition trunk = root.addOrReplaceChild("body", body, PartPose.offset(0, HIPS, 0));
		// It carries its head low, and before it.
		PartDefinition skull = trunk.addOrReplaceChild("head", head, PartPose.offset(0, -4, 0));
		skull.addOrReplaceChild("right_ear", rightEar, PartPose.offset(-2.2F, -4, -1));
		skull.addOrReplaceChild("left_ear", leftEar, PartPose.offset(2.2F, -4, -1));
		trunk.addOrReplaceChild("right_arm", rightArm, PartPose.offset(-2.35F, -4, 0));
		trunk.addOrReplaceChild("left_arm", leftArm, PartPose.offset(2.35F, -4, 0));
		root.addOrReplaceChild("right_leg", rightLeg, PartPose.offset(-1, HIPS, 0));
		root.addOrReplaceChild("left_leg", leftLeg, PartPose.offset(1, HIPS, 0));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(ElfRenderState state) {
		super.setupAnim(state);
		float time = state.ageInTicks;
		if (state.asleep) {
			curlUp(time);
			if (state.outdoors) {
				lie();
			}
			return;
		}
		if (state.sitting) {
			sit(state, time);
			return;
		}
		float gladness = Math.clamp((state.mood - 0.25F) / 0.5F, 0, 1);
		float pace = Math.min(1, state.walkAnimationSpeed);
		float swing = Mth.cos(state.walkAnimationPos * STEP) * pace;
		rightLeg.xRot = swing;
		leftLeg.xRot = -swing;
		if (state.shackles) {
			// Feet apart, or there would be no room for the chain between them.
			rightLeg.zRot = 0.17F;
			leftLeg.zRot = -0.17F;
		}

		// It stoops, the more so the sadder it is.
		float stoop = 0.4F - 0.18F * gladness;
		body.xRot = stoop;
		head.xRot = state.xRot * Mth.DEG_TO_RAD - stoop + 0.25F * (1 - gladness);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;

		float breath = Mth.cos(time * 0.09F) * 0.04F + 0.04F;
		rightArm.zRot = breath;
		leftArm.zRot = -breath;
		if (state.gathering) {
			// Arms up and trembling, as if it lifted something heavy that nobody else can see.
			rightArm.xRot = leftArm.xRot = -2.2F - stoop + 0.06F * Mth.sin(time * 1.9F);
		} else if (!state.load.isEmpty()) {
			rightArm.xRot = leftArm.xRot = -1.2F - stoop;
		} else {
			rightArm.xRot = -swing * 0.8F - stoop;
			leftArm.xRot = swing * 0.8F - stoop;
		}
		if (!state.lantern.isEmpty() && !state.gathering) {
			// Held out a little to the side, clear of its knees and of what it carries.
			rightArm.xRot = -1.35F - stoop + swing * 0.06F;
			rightArm.zRot = 0.1F;
			rightArm.yRot = 0.35F;
		}
		ears(gladness, time);
	}

	/** Up when it is glad, and down beside its face when it is not. Now and then one twitches. */
	private void ears(float gladness, float time) {
		float up = Mth.lerp(gladness, -1, 0.25F);
		float twitch = time % 130 < 6 ? Mth.sin(time * 1.6F) * 0.14F : 0;
		rightEar.zRot = up + twitch;
		leftEar.zRot = -up;
		rightEar.yRot = -0.4F;
		leftEar.yRot = 0.4F;
	}

	/** On the ground, with its hands on its knees, and awake. */
	private void sit(ElfRenderState state, float time) {
		curlUp(time);
		body.xRot = 0.45F;
		head.xRot = state.xRot * Mth.DEG_TO_RAD - 0.35F;
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.zRot = 0;
		ears(Math.clamp((state.mood - 0.25F) / 0.5F, 0, 1), time);
	}

	/** Sitting on its cushion with its head on its chest. The cushion is a pixel higher than the floor it is put on. */
	private void curlUp(float time) {
		body.y = 22 + 0.1F * Mth.sin(time * 0.06F);
		body.z = 3;
		body.xRot = 0.7F;
		head.xRot = -0.35F;
		head.zRot = 0.15F;
		rightEar.zRot = -1.1F;
		leftEar.zRot = 1.1F;
		rightEar.yRot = -0.4F;
		leftEar.yRot = 0.4F;
		rightLeg.y = leftLeg.y = 22;
		rightLeg.z = leftLeg.z = 2;
		rightLeg.xRot = leftLeg.xRot = -Mth.HALF_PI;
		rightLeg.yRot = 0.15F;
		leftLeg.yRot = -0.15F;
		rightArm.xRot = leftArm.xRot = -1.3F;
	}

	/** On its side on the ground, with its knees drawn up and its ears laid back. */
	private void lie() {
		root().zRot = Mth.HALF_PI;
		root().x = 18;
		root().y = 21.2F;
		head.xRot = 0.1F;
		head.zRot = 0;
		rightEar.zRot = leftEar.zRot = 0;
		rightEar.yRot = 1.55F;
		leftEar.yRot = -1.55F;
		rightLeg.xRot = leftLeg.xRot = -1.9F;
		rightLeg.yRot = leftLeg.yRot = 0;
	}

	/** Moves to where its hands hold something, upright and facing the way it faces. */
	void toHands(PoseStack pose, boolean both) {
		body.translateAndRotate(pose);
		pose.rotate(Axis.XP.rotation(-body.xRot));
		// With a lantern in the one hand, all the rest is in the other.
		pose.translate(both ? 0 : 2 / 16F, -2.6F / 16, -8.5F / 16);
		pose.rotateDegrees(Axis.XP, 180);
	}

	/** Moves to under its right hand, upright, and swinging as it walks. */
	void toLantern(PoseStack pose, ElfRenderState state) {
		body.translateAndRotate(pose);
		rightArm.translateAndRotate(pose);
		pose.translate(0, 5.6F / 16, 0);
		pose.rotate(Axis.XP.rotation(-rightArm.xRot));
		pose.rotate(Axis.YP.rotation(-rightArm.yRot));
		pose.rotate(Axis.ZP.rotation(-rightArm.zRot));
		float swing = 0.03F * Mth.sin(state.ageInTicks * 0.08F) + 0.2F * Math.min(1, state.walkAnimationSpeed) * Mth.sin(state.walkAnimationPos * STEP);
		pose.rotate(Axis.XP.rotation(swing - body.xRot));
	}
}
