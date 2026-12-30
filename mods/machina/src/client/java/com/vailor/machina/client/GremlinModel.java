package com.vailor.machina.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * A spirit of tools and machinery: a broad head on a hunched little body, with a jaw that juts out and arms that nearly
 * reach the ground. What sets the looks apart hangs on the same bones: see {@link GremlinShapes}.
 */
class GremlinModel extends EntityModel<GremlinRenderState> {
	static final float HIPS = 17;
	private static final float STOOP = 0.36F;
	/** As player legs swing, only quicker, for they are short. */
	private static final float STEP = 1.2F;
	/** Ticks from one blow of the hammer to the next. */
	private static final float BLOW = 16;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart rightEar;
	private final ModelPart leftEar;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart tool;

	GremlinModel(ModelPart root) {
		// Teeth and rags are sheets with two sides. Without culling the two would flicker.
		super(root, RenderTypes::entityCutoutCull);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		rightEar = head.getChild("right_ear");
		leftEar = head.getChild("left_ear");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
		tool = rightArm.getChild("tool");
	}

	@Override
	public void setupAnim(GremlinRenderState state) {
		super.setupAnim(state);
		tool.visible = state.tool;
		float time = state.ageInTicks;
		float pace = Math.min(1, state.walkAnimationSpeed);
		float swing = Mth.cos(state.walkAnimationPos * STEP) * pace;
		float breath = Mth.sin(time * 0.1F);
		float shake = state.glee * Mth.sin(time * 1.5F);

		// Up slowly and down hard; the last quarter of each blow is the way down.
		float beat = time % BLOW / BLOW;
		float raised = beat < 0.75F ? Mth.sin(beat / 0.75F * Mth.HALF_PI) : 1 - (beat - 0.75F) / 0.25F;
		float blow = state.work * (raised - 0.35F);

		rightLeg.xRot = swing * 1.1F;
		leftLeg.xRot = -swing * 1.1F;
		// It waddles.
		body.zRot = Mth.sin(state.walkAnimationPos * STEP) * pace * 0.12F;
		body.y = HIPS + 0.12F * breath - Math.abs(swing) * 0.4F + 0.3F * shake;
		body.xRot = STOOP - 0.3F * blow;

		head.xRot = state.xRot * Mth.DEG_TO_RAD - body.xRot + 0.1F * state.work - 0.25F * state.glee;
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.zRot = -body.zRot + 0.04F * Mth.sin(time * 0.045F);
		// Now and then its teeth chatter.
		jaw.xRot = 0.06F + 0.03F * breath + (time % 170 < 14 ? 0.09F * Math.abs(Mth.sin(time * 1.6F)) : 0) + state.glee * (0.3F + 0.12F * Mth.sin(time * 1.5F));

		float twitch = time % 110 < 6 ? Mth.sin(time * 1.6F) * 0.18F : 0;
		rightEar.zRot += twitch + 0.05F * breath + 0.1F * swing;
		leftEar.zRot += -0.05F * breath + 0.1F * swing;

		float rest = 1 - state.work;
		rightArm.xRot = -STOOP + rest * -swing * 0.8F + state.work * (-0.1F - 2.2F * raised);
		leftArm.xRot = -STOOP + rest * swing * 0.8F + state.work * -0.75F;
		// Outward, past its head: over its shoulder that is the other way round.
		rightArm.zRot = 0.12F + 0.03F * breath + state.work * (0.1F - 0.55F * raised);
		leftArm.zRot = -0.12F - 0.03F * breath + 0.35F * state.work;
	}
}
