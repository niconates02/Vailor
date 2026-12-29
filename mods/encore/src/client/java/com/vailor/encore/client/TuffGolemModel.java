package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * One heavy block without a neck, arms down to the ground and a cloth around its body. The stone and the cloth are two sets of boxes on the same bones, so that the
 * cloth can be dyed: one class moves both.
 */
final class TuffGolemModel extends EntityModel<TuffGolemRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("tuff_golem"), "main");
	static final ModelLayerLocation CLOAK_LAYER = new ModelLayerLocation(EncoreMod.id("tuff_golem"), "cloak");
	private static final float STEP = 1.1F;
	private static final int TICKS_BETWEEN_BLINKS = 90;

	private final ModelPart torso;
	private final ModelPart head;
	private final ModelPart eyes;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	TuffGolemModel(ModelPart root) {
		super(root);
		torso = root.getChild("torso");
		head = torso.getChild("head");
		eyes = head.getChild("eyes");
		rightArm = torso.getChild("right_arm");
		leftArm = torso.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	static LayerDefinition createLayer() {
		return bones(
				CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -6, -3.5F, 9, 6, 7)
						// Of the cloth only the hem is here: it stays golden, whatever the dye.
						.texOffs(0, 30).addBox(-5, -5.8F, -4, 10, 6, 8),
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -8, -4, 9, 8, 8)
						.texOffs(34, 0).addBox(-1.5F, -5, -6, 3, 4, 2),
				CubeListBuilder.create().texOffs(46, 0).addBox(-2.5F, -5, -4.1F, 1, 2, 0.1F)
						.texOffs(46, 0).addBox(1.5F, -5, -4.1F, 1, 2, 0.1F),
				CubeListBuilder.create().texOffs(32, 16).addBox(-1.5F, 0, -2.5F, 3, 10, 5),
				CubeListBuilder.create().texOffs(34, 8).addBox(-2, 0, -3, 4, 2, 5));
	}

	static LayerDefinition createCloakLayer() {
		CubeListBuilder none = CubeListBuilder.create();
		return bones(CubeListBuilder.create().texOffs(0, 30).addBox(-5, -5.8F, -4, 10, 6, 8), none, none, none, none);
	}

	private static LayerDefinition bones(CubeListBuilder torsoBoxes, CubeListBuilder headBoxes, CubeListBuilder eyeBoxes,
			CubeListBuilder arm, CubeListBuilder leg) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition torso = root.addOrReplaceChild("torso", torsoBoxes, PartPose.offset(0, 22, 0));
		PartDefinition head = torso.addOrReplaceChild("head", headBoxes, PartPose.offset(0, -6, 0));
		head.addOrReplaceChild("eyes", eyeBoxes, PartPose.ZERO);
		torso.addOrReplaceChild("right_arm", arm, PartPose.offset(-6.5F, -8.5F, 0));
		torso.addOrReplaceChild("left_arm", arm, PartPose.offset(6.5F, -8.5F, 0));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-2.3F, 22, 0));
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(2.3F, 22, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(TuffGolemRenderState state) {
		super.setupAnim(state);
		float awake = state.awake;
		float lift = Mth.smoothstep(state.lift);
		float pace = Math.min(1, state.walkAnimationSpeed * 2.2F) * awake;
		float step = state.walkAnimationPos * STEP;
		float swing = Mth.sin(step);

		// It has no knees: it rocks from foot to foot, and each step lands with a little hop.
		rightLeg.xRot = swing * 0.9F * pace;
		leftLeg.xRot = -swing * 0.9F * pace;
		rightLeg.y -= Math.max(0, Mth.cos(step)) * 0.8F * pace;
		leftLeg.y -= Math.max(0, -Mth.cos(step)) * 1.1F * pace;
		torso.zRot = Mth.cos(step) * 0.14F * pace;
		torso.yRot = swing * 0.12F * pace;
		torso.y -= Math.abs(Mth.cos(step)) * 0.7F * pace;

		// The head comes a moment late, as a heavy one would.
		head.zRot = -Mth.cos(step - 0.6F) * 0.12F * pace;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.45F * awake;
		head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.3F * awake;

		// Waking up shakes the dust off.
		float shaking = awake * (1 - awake) * 4;
		torso.zRot += Mth.sin(state.ageInTicks * 2.4F) * 0.07F * shaking;
		head.yRot += Mth.sin(state.ageInTicks * 1.7F) * 0.2F * shaking;

		boolean holds = !state.treasure.isEmpty();
		float front = holds ? -1 : -0.08F * awake;
		float up = holds ? -2.95F : -0.08F;
		rightArm.xRot = Mth.lerp(lift, front, up) + (holds ? 0 : -swing * 0.7F * pace);
		leftArm.xRot = Mth.lerp(lift, front, up) + (holds ? 0 : swing * 0.7F * pace);
		rightArm.yRot = holds ? -0.35F * (1 - lift) : 0;
		leftArm.yRot = holds ? 0.35F * (1 - lift) : 0;

		boolean blinks = state.ageInTicks % TICKS_BETWEEN_BLINKS < 3;
		eyes.visible = awake > 0.5F && !blinks;
	}

	/** Moves to the middle of whatever it shows, upright and facing the way it faces. */
	void toTreasure(PoseStack pose, TuffGolemRenderState state) {
		float lift = Mth.smoothstep(state.lift);
		torso.translateAndRotate(pose);
		float arc = Mth.sin(lift * Mth.PI) * 5;
		pose.translate(0, Mth.lerp(lift, -4.6F, -19.2F) / 16, (Mth.lerp(lift, -9.4F, 0) - arc) / 16);
		pose.rotateDegrees(Axis.XP, 180);
	}
}
