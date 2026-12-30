package com.vailor.stonewake.client;

import com.vailor.stonewake.StonewakeMod;
import com.vailor.stonewake.domain.obsidian.Look;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.joml.Vector3fc;

/** Nine bodies of three sizes, and one way to move them: heavy ones with long legs step slowly, small ones trip along. */
final class ObsidianGolemModel extends EntityModel<ObsidianGolemRenderState> {
	/** Long strides: with short legs under so much stone anything quicker would look like tripping. */
	private static final float STEP = 0.5F;
	/** The legs, in pixels, for which that is right. */
	private static final float LEGS = 7;
	/** It looks around with half its neck and half its eyes. */
	private static final float LOOKS_ABOUT = 0.6F;
	/** How far the arms sink into its sides on the way, because of door frames. */
	private static final float TUCKED = 1;
	/** The parts of a blow. The harm is done as it starts, so the arm must be up and down again at once, and then has time. */
	private static final float TOP = 0.12F;
	private static final float HIT = 0.3F;
	private static final float STAYS = 0.45F;
	private static final float LANDED = -0.75F;

	enum Limb {
		BODY, HEAD, ARM, LEG
	}

	/** x of what is there twice is the inner edge of the left one. up counts from the ground, z from the face backwards. */
	private record Box(Limb limb, boolean twice, int u, int v, float x, float up, float z, int wide, int high, int deep) {
	}

	/**
	 * Where the boxes of one look are, and where its limbs hang.
	 *
	 * @param hips up from the ground, as are the shoulders and the neck
	 * @param raises how far its arm goes up for a blow without going through its horns
	 * @param tear where a drop falls from its face: aside, up and ahead
	 */
	static final class Shape {
		private final int sheetWide;
		private final int sheetHigh;
		private final float hips;
		private final float shoulders;
		private final float neck;
		private final float neckBack;
		private final float raises;
		private final Vector3fc tear;
		private final List<Box> boxes = new ArrayList<>();

		Shape(int sheetWide, int sheetHigh, float hips, float shoulders, float neck, float neckBack, float raises, Vector3fc tear) {
			this.sheetWide = sheetWide;
			this.sheetHigh = sheetHigh;
			this.hips = hips;
			this.shoulders = shoulders;
			this.neck = neck;
			this.neckBack = neckBack;
			this.raises = raises;
			this.tear = tear;
		}

		Shape box(Limb limb, int u, int v, float x, float up, float z, int wide, int high, int deep) {
			boxes.add(new Box(limb, false, u, v, x, up, z, wide, high, deep));
			return this;
		}

		/** On a head or a body: the same again on the other side. */
		Shape pair(Limb limb, int u, int v, float x, float up, float z, int wide, int high, int deep) {
			boxes.add(new Box(limb, true, u, v, x, up, z, wide, high, deep));
			return this;
		}

		Vector3fc tear() {
			return tear;
		}

		private Box first(Limb limb) {
			return boxes.stream().filter(box -> box.limb == limb).findFirst().orElseThrow();
		}

		private boolean hasHead() {
			return boxes.stream().anyMatch(box -> box.limb == Limb.HEAD);
		}

		/** What its legs are thick at the back, where it sits on them. */
		private float seat() {
			Box leg = first(Limb.LEG);
			return leg.z + leg.deep - 0.5F;
		}

		/** Whether its legs are long enough to stretch out. */
		private boolean stretches() {
			return hips > seat();
		}

		/** How far it comes down to sit, in pixels. */
		float sits() {
			return stretches() ? hips - seat() : hips - 0.5F;
		}

		/** Beside a middle of its own if there are two of it. */
		private float beside(Limb limb) {
			return limb == Limb.ARM || limb == Limb.LEG ? first(limb).x + first(limb).wide / 2F : 0;
		}

		private float height(Limb limb) {
			return switch (limb) {
				case BODY, LEG -> hips;
				case ARM -> shoulders;
				case HEAD -> neck;
			};
		}

		private CubeListBuilder boxes(Limb limb, boolean left) {
			CubeListBuilder made = CubeListBuilder.create();
			boolean single = limb == Limb.BODY || limb == Limb.HEAD;
			float aside = beside(limb), back = limb == Limb.HEAD ? neckBack : 0;
			for (Box box : boxes) {
				if (box.limb != limb) {
					continue;
				}
				float y = height(limb) - box.up - box.high, z = box.z - back;
				made.texOffs(box.u, box.v);
				if (single && !box.twice) {
					made.addBox(box.x, y, z, box.wide, box.high, box.deep);
					continue;
				}
				if (single || !left) {
					made.addBox(aside - box.x - box.wide, y, z, box.wide, box.high, box.deep);
				}
				if (single || left) {
					made.mirror().addBox(box.x - aside, y, z, box.wide, box.high, box.deep).mirror(false);
				}
			}
			return made;
		}

		LayerDefinition layer() {
			MeshDefinition mesh = new MeshDefinition();
			PartDefinition root = mesh.getRoot();
			float legs = beside(Limb.LEG), arms = beside(Limb.ARM);
			root.addOrReplaceChild("right_leg", boxes(Limb.LEG, false), PartPose.offset(-legs, GROUND - hips, 0));
			root.addOrReplaceChild("left_leg", boxes(Limb.LEG, true), PartPose.offset(legs, GROUND - hips, 0));
			PartDefinition body = root.addOrReplaceChild("body", boxes(Limb.BODY, false), PartPose.offset(0, GROUND - hips, 0));
			body.addOrReplaceChild("head", boxes(Limb.HEAD, false), PartPose.offset(0, hips - neck, neckBack));
			body.addOrReplaceChild("right_arm", boxes(Limb.ARM, false), PartPose.offset(-arms, hips - shoulders, 0));
			body.addOrReplaceChild("left_arm", boxes(Limb.ARM, true), PartPose.offset(arms, hips - shoulders, 0));
			return LayerDefinition.create(mesh, sheetWide, sheetHigh);
		}
	}

	private static final float GROUND = 24;

	private final Shape shape;
	private final boolean hasHead;
	/** Times the legs this walk was made for. */
	private final float legs;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	ObsidianGolemModel(Look look, ModelPart root) {
		super(root);
		shape = ObsidianGolemShapes.ALL.get(look);
		hasHead = shape.hasHead();
		legs = shape.hips / LEGS;
		body = root.getChild("body");
		head = body.getChild("head");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	static ModelLayerLocation layer(Look look) {
		return new ModelLayerLocation(StonewakeMod.id("obsidian_golem/" + look.id()), "main");
	}

	@Override
	public void setupAnim(ObsidianGolemRenderState state) {
		super.setupAnim(state);
		float awake = 1 - state.resting;
		float pace = Math.min(1, state.walkAnimationSpeed * 1.6F) * awake;
		float step = state.walkAnimationPos * STEP / Math.clamp(Mth.sqrt(legs), 0.7F, 1.5F);
		float swing = Mth.sin(step) * pace;
		float run = state.running * pace;

		rightLeg.xRot = swing * Mth.lerp(run, 0.65F, 1) * Math.min(1, legs + 0.15F);
		leftLeg.xRot = -rightLeg.xRot;
		rightArm.xRot = -swing * Mth.lerp(run, 0.3F, 0.42F) + run * 0.12F;
		leftArm.xRot = swing * Mth.lerp(run, 0.3F, 0.42F) + run * 0.12F;
		body.zRot = Mth.cos(step) * 0.035F * pace;
		body.y -= Math.abs(Mth.cos(step)) * Mth.lerp(run, 0.4F, 0.9F) * pace * Math.clamp(legs, 0.5F, 1.6F);
		body.xRot = run * 0.2F;
		tuck(Math.max(pace, state.resting));

		sit(state.resting);
		cover(state.covering * awake);
		strike(state.blow);
		thank(state.mending * awake);

		float aside = state.yRot * Mth.DEG_TO_RAD * looksAbout() * awake;
		float up = state.xRot * Mth.DEG_TO_RAD * 0.4F * awake;
		if (hasHead) {
			// Its eyes stay on whatever it looks at, however its body leans.
			head.yRot += aside - body.yRot;
			head.xRot += up - body.xRot;
		} else {
			// It is all head.
			body.yRot += aside;
			body.xRot += up * 0.5F;
		}
	}

	/** Of what it turns, how much its head does. One whose horns are close to its shoulders has little room. */
	float looksAbout() {
		return shape.neck > 25 && shape.neckBack < -3 ? LOOKS_ABOUT / 2 : LOOKS_ABOUT;
	}

	Shape shape() {
		return shape;
	}

	private void tuck(float far) {
		rightArm.x += TUCKED * far;
		leftArm.x -= TUCKED * far;
	}

	/** On the ground, its legs stretched out and its hands beside them. */
	private void sit(float down) {
		body.y += shape.sits() * down;
		if (shape.stretches()) {
			rightLeg.y += shape.sits() * down;
			leftLeg.y += shape.sits() * down;
			rightLeg.xRot -= Mth.HALF_PI * down;
			leftLeg.xRot -= Mth.HALF_PI * down;
			rightLeg.yRot = 0.12F * down;
			leftLeg.yRot = -0.12F * down;
		}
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
		float raised = shape.raises;
		float arm;
		float lean;
		if (blow < TOP) {
			arm = raised * Mth.smoothstep(blow / TOP);
			lean = -0.12F * Mth.smoothstep(blow / TOP);
		} else if (blow < HIT) {
			float down = Mth.square((blow - TOP) / (HIT - TOP));
			arm = Mth.lerp(down, raised, LANDED);
			lean = Mth.lerp(down, -0.12F, 0.3F);
		} else {
			float back = 1 - Mth.smoothstep(Math.max(0, (blow - STAYS) / (1 - STAYS)));
			arm = LANDED * back;
			lean = 0.3F * back;
		}
		float far = arm / raised;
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
