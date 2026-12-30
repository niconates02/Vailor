package com.vailor.stonewake.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The small heavy ones, kin to the copper golem: a big head on a squat body, arms that hang to the ground, hardly any legs. */
abstract class StoutGolemModel extends EntityModel<GolemRenderState> {
	private static final float LOOKS_ABOUT = 0.5F;
	private static final float NODS = 0.3F;
	/** How far one at rest sinks onto its feet. */
	private static final float SETTLES = 0.7F;

	final ModelPart body;
	final ModelPart head;
	final ModelPart rightArm;
	final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final Gait gait;

	/**
	 * @param step how quickly it puts one foot before the other
	 * @param rocks how far it leans over the foot it stands on
	 * @param hops how high it comes between two steps
	 * @param droops how low its head hangs at rest
	 */
	record Gait(float step, float rocks, float hops, float droops) {
	}

	/** @param head what turns when it looks about */
	StoutGolemModel(ModelPart root, ModelPart head, Gait gait) {
		super(root);
		this.head = head;
		this.gait = gait;
		body = root.getChild("body");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	/** x and y are those of the left one; the right one mirrors them. */
	static void pair(PartDefinition on, String name, CubeListBuilder boxes, float x, float y, float tilt) {
		on.addOrReplaceChild("right_" + name, boxes, PartPose.offsetAndRotation(-x, y, 0, 0, 0, tilt));
		on.addOrReplaceChild("left_" + name, boxes, PartPose.offsetAndRotation(x, y, 0, 0, 0, -tilt));
	}

	/** Two leaves of paper crossing, as plants are in this world. */
	static void cross(PartDefinition on, String name, CubeListBuilder leaf, float x, float y, float z) {
		on.addOrReplaceChild(name + "_a", leaf, PartPose.offsetAndRotation(x, y, z, 0, Mth.PI / 4, 0));
		on.addOrReplaceChild(name + "_b", leaf, PartPose.offsetAndRotation(x, y, z, 0, -Mth.PI / 4, 0));
	}

	@Override
	public final void setupAnim(GolemRenderState state) {
		super.setupAnim(state);
		float awake = 1 - state.resting;
		float pace = Math.min(1, state.walkAnimationSpeed * 2.2F);
		float step = state.walkAnimationPos * gait.step;
		float swing = Mth.sin(step) * pace;

		// Without knees it rocks from foot to foot.
		rightLeg.xRot = swing * 0.8F;
		leftLeg.xRot = -swing * 0.8F;
		rightArm.xRot = -swing * 0.5F;
		leftArm.xRot = swing * 0.5F;
		body.zRot = Mth.cos(step) * gait.rocks * pace;
		body.y += SETTLES * state.resting - Math.abs(Mth.cos(step)) * gait.hops * pace;

		head.yRot = state.yRot * Mth.DEG_TO_RAD * LOOKS_ABOUT * awake;
		head.xRot = Mth.lerp(state.resting, state.xRot * Mth.DEG_TO_RAD * NODS, gait.droops);
		pose(state);
	}

	/** What only this golem does or carries. */
	abstract void pose(GolemRenderState state);
}
