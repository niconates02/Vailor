package com.vailor.stonewake.client;

import com.vailor.stonewake.StonewakeMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** As tall as a player: a big head pushed forward over a stooping body, arms that hang almost to the ground. */
final class ObsidianGolemModel extends EntityModel<ObsidianGolemRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("obsidian_golem"), "main");
	/** Of the model, not of the walk: it looks around with half its neck and half its eyes. */
	static final float LOOKS_ABOUT = 0.6F;
	/** How far it comes down to sit, in pixels. */
	static final float SITS = 4.5F;

	/** Long strides: with short legs under so much stone anything quicker would look like tripping. */
	private static final float STEP = 0.5F;
	/** How far the arms sink into its sides on the way, because of door frames. */
	private static final float TUCKED = 1;
	/** The parts of a blow. The harm is done as it starts, so the arm must be up and down again at once, and then has time. */
	private static final float TOP = 0.12F;
	private static final float HIT = 0.3F;
	private static final float STAYS = 0.45F;
	private static final float RAISED = -2.7F;
	private static final float LANDED = -0.75F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	ObsidianGolemModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		StoutGolemModel.pair(root, "leg", CubeListBuilder.create().texOffs(46, 20).addBox(-2, 0, -2, 4, 7, 5), 3.25F, 17, 0);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -13, -4, 14, 13, 9)
				.texOffs(64, 20).addBox(-4, -16, 3, 8, 3, 3), PartPose.offset(0, 17, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(46, 0).addBox(-5.5F, -9.5F, -6, 11, 10, 10)
				.texOffs(108, 0).addBox(-1.5F, -4.5F, -8, 3, 6, 2), PartPose.offset(0, -13, -1));
		StoutGolemModel.pair(body, "arm", CubeListBuilder.create().texOffs(88, 0).addBox(-2, -1, -3, 4, 17, 6), 9, -11, 0);
		return LayerDefinition.create(mesh, 128, 32);
	}

	@Override
	public void setupAnim(ObsidianGolemRenderState state) {
		super.setupAnim(state);
		float awake = 1 - state.resting;
		float pace = Math.min(1, state.walkAnimationSpeed * 1.6F) * awake;
		float step = state.walkAnimationPos * STEP;
		float swing = Mth.sin(step) * pace;
		float run = state.running * pace;

		rightLeg.xRot = swing * Mth.lerp(run, 0.65F, 1);
		leftLeg.xRot = -rightLeg.xRot;
		rightArm.xRot = -swing * Mth.lerp(run, 0.3F, 0.42F) + run * 0.12F;
		leftArm.xRot = swing * Mth.lerp(run, 0.3F, 0.42F) + run * 0.12F;
		body.zRot = Mth.cos(step) * 0.035F * pace;
		body.y -= Math.abs(Mth.cos(step)) * Mth.lerp(run, 0.4F, 0.9F) * pace;
		body.xRot = run * 0.2F;
		tuck(Math.max(pace, state.resting));

		sit(state.resting);
		cover(state.covering * awake);
		strike(state.blow);
		thank(state.mending * awake);

		// Its eyes stay on whatever it looks at, however its body leans.
		head.yRot += state.yRot * Mth.DEG_TO_RAD * LOOKS_ABOUT * awake - body.yRot;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F * awake - body.xRot;
	}

	private void tuck(float far) {
		rightArm.x += TUCKED * far;
		leftArm.x -= TUCKED * far;
	}

	/** On the ground, its legs stretched out and its hands beside them. */
	private void sit(float down) {
		body.y += SITS * down;
		rightLeg.y += SITS * down;
		leftLeg.y += SITS * down;
		rightLeg.xRot -= Mth.HALF_PI * down;
		leftLeg.xRot -= Mth.HALF_PI * down;
		rightLeg.yRot = 0.12F * down;
		leftLeg.yRot = -0.12F * down;
		rightArm.xRot -= 0.95F * down;
		leftArm.xRot -= 0.95F * down;
		head.xRot += 0.3F * down;
	}

	/** Feet apart, arms before its chest, its head behind them. */
	private void cover(float far) {
		rightArm.xRot = Mth.lerp(far, rightArm.xRot, -1.45F);
		leftArm.xRot = Mth.lerp(far, leftArm.xRot, -1.2F);
		rightArm.yRot = -0.75F * far;
		leftArm.yRot = 0.75F * far;
		body.xRot += 0.16F * far;
		head.xRot += 0.25F * far;
		rightLeg.zRot = 0.14F * far;
		leftLeg.zRot = -0.14F * far;
	}

	private void strike(float blow) {
		if (blow <= 0) {
			return;
		}
		float arm;
		float lean;
		if (blow < TOP) {
			arm = RAISED * Mth.smoothstep(blow / TOP);
			lean = -0.12F * Mth.smoothstep(blow / TOP);
		} else if (blow < HIT) {
			float down = Mth.square((blow - TOP) / (HIT - TOP));
			arm = Mth.lerp(down, RAISED, LANDED);
			lean = Mth.lerp(down, -0.12F, 0.3F);
		} else {
			float back = 1 - Mth.smoothstep(Math.max(0, (blow - STAYS) / (1 - STAYS)));
			arm = LANDED * back;
			lean = 0.3F * back;
		}
		float far = arm / RAISED;
		rightArm.xRot = Mth.lerp(Math.min(1, far * 4), rightArm.xRot, arm);
		body.xRot += lean;
		body.yRot = -lean * 0.8F;
	}

	/** It straightens up and nods, once. */
	private void thank(float along) {
		float far = Mth.sin(along * Mth.PI);
		body.xRot -= 0.08F * far;
		head.xRot += 0.35F * Mth.sin(along * Mth.TWO_PI) * far;
	}
}
