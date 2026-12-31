package com.vailor.wilds.client.dryland;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The coyote and the jackal: the plain build of the game's own wolf, the coyote a little smaller with a brush of a tail, the jackal
 * a size smaller on longer legs with tall ears. Gestures: high howls, low hunts, threat snarls.
 */
public class WildDogModel extends GestureModel {
	/** The box of a part: width, height, depth. */
	private record Box(float w, float h, float d) {
	}

	/**
	 * @param legs   their length
	 * @param lean   how far the neck reaches forward, in radians
	 * @param spread how far the ears tilt outwards
	 * @param carry  how high the tail is held; below 0 it hangs
	 */
	private record Build(float legs, Box chest, Box hips, Box neck, float lean, Box head, float muzzle, Box ear, float spread,
			Box tail, float carry) {
		float length() {
			return chest.d + hips.d;
		}
	}

	private static final Build COYOTE = new Build(8, new Box(7, 7, 6), new Box(5, 6, 9), new Box(5, 5, 4), 1.15F,
			new Box(6, 6, 4), 5, new Box(2, 3, 1), 0.08F, new Box(3, 3, 9), -0.95F);
	private static final Build JACKAL = new Build(9, new Box(6, 5, 5), new Box(4, 4, 8), new Box(4, 4, 4), 0.85F,
			new Box(5, 5, 4), 4, new Box(3, 4, 1), 0.35F, new Box(2, 2, 8), -1.1F);

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;
	private final float legs;

	public WildDogModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		jaw = head.getChild("jaw");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = body.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
		legs = 24 - leftHind.getInitialPose().y();
	}

	public static LayerDefinition createCoyote() {
		return create(COYOTE).apply(MeshTransformer.scaling(0.9F));
	}

	public static LayerDefinition createJackal() {
		return create(JACKAL);
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, Box size) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, size.w, size.h, size.d);
	}

	/** Texture positions match wild_dog() in art/dry_land.py. The body turns about the hips. */
	private static LayerDefinition create(Build b) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float top = 24 - b.legs + 1 - b.chest.h;
		float rear = b.length() / 2;
		// The hips start a hair inside the chest and end a hair above it, so that no two faces share a plane.
		PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -b.chest.w / 2, 0, -b.length(), b.chest)
				.texOffs(26, 0).addBox(-b.hips.w / 2, b.chest.h - b.hips.h - 0.1F, -b.hips.d - 0.1F, b.hips.w, b.hips.h, b.hips.d),
				PartPose.offset(0, top, rear));
		PartDefinition neck = body.addOrReplaceChild("neck", box(0, 15, -b.neck.w / 2, 1 - b.neck.h, -b.neck.d / 2, b.neck),
				PartPose.offsetAndRotation(0, b.chest.h * 0.45F, 1.2F - b.length(), b.lean, 0, 0));
		// Head and snout rest on the same line; the lower jaw is the last pixel of the snout.
		float chin = 2;
		float face = 1.5F - b.head.d;
		PartDefinition head = neck.addOrReplaceChild("head", box(18, 15, -b.head.w / 2, chin - b.head.h, face, b.head)
				.texOffs(38, 15).addBox(-1.5F, chin - 3, face - b.muzzle, 3, 2, b.muzzle),
				PartPose.offsetAndRotation(0, 0.5F - b.neck.h, 0, -b.lean, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(38, 22).addBox(-1.5F, 0, -b.muzzle, 3, 1, b.muzzle), PartPose.offset(0, chin - 1, face));
		for (int side = -1; side <= 1; side += 2) {
			head.addOrReplaceChild(side > 0 ? "left_ear" : "right_ear", CubeListBuilder.create().texOffs(54, 15).mirror(side < 0)
							.addBox(-b.ear.w / 2, 0.5F - b.ear.h, -0.5F, b.ear.w, b.ear.h, b.ear.d),
					PartPose.offsetAndRotation(side * (b.head.w / 2 - b.ear.w / 2 + 0.3F), chin - b.head.h, 0, 0, 0, side * b.spread));
		}
		body.addOrReplaceChild("tail", box(8, 25, -b.tail.w / 2, -b.tail.h / 2, -0.8F, b.tail),
				PartPose.offsetAndRotation(0, b.chest.h - b.hips.h + b.tail.h / 2 + 0.3F, -0.3F, b.carry, 0, 0));

		// Inside the hips, or the two sides would flicker.
		float out = b.hips.w / 2 - 1 + 0.2F;
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 25).mirror(side < 0).addBox(-1, 0, -1, 2, b.legs, 2);
			root.addOrReplaceChild(name + "front_leg", leg, PartPose.offset(side * (b.chest.w / 2 - 1.5F), 24 - b.legs, rear - b.length() + 2.5F));
			root.addOrReplaceChild(name + "hind_leg", leg, PartPose.offset(side * out, 24 - b.legs, rear - 1.6F));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		if (state.isBaby) {
			head.xScale = head.yScale = head.zScale = 1.3F;
			tail.zScale = 0.7F;
		}
		look(head, state);
		walk(state, 1.1F, leftFront, rightFront, leftHind, rightHind);
		tail.yRot += Mth.cos(state.walkAnimationPos * 0.6662F) * 0.35F * state.walkAnimationSpeed;
		tail.xRot += 0.45F * state.walkAnimationSpeed;
		jaw.xRot += 0.6F * state.bite;
		head.xRot -= 0.15F * state.bite;
		howl(shown.high(), state.ageInTicks);
		hunt(shown.low());
		snarl(shown.threat());
		lie(state.rest);
	}

	private void howl(float much, float age) {
		neck.xRot -= 0.55F * much;
		head.xRot -= (0.55F + 0.05F * Mth.sin(age * 0.5F)) * much;
		jaw.xRot += (0.17F + 0.04F * Mth.sin(age * 0.5F)) * much;
		leftEar.xRot -= 0.5F * much;
		rightEar.xRot -= 0.5F * much;
	}

	/** Creeps: belly low between bent shoulders, head stretched out level with the back, tail straight behind. */
	private void hunt(float much) {
		float low = legs * 0.38F;
		body.y += low * much;
		neck.xRot += 0.45F * much;
		head.xRot -= 0.35F * much;
		leftFront.xRot -= 0.45F * much;
		rightFront.xRot -= 0.1F * much;
		leftHind.xRot += 0.15F * much;
		rightHind.xRot += 0.5F * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			// Keeps the paws on the ground however the leg is set.
			leg.y += legs * (1 - Mth.cos(leg.xRot)) * much;
		}
		tail.xRot += (-0.25F - tail.xRot) * much;
	}

	private void snarl(float much) {
		neck.xRot += 0.3F * much;
		head.xRot -= 0.2F * much;
		jaw.xRot += 0.25F * much;
		leftEar.xRot -= 0.7F * much;
		rightEar.xRot -= 0.7F * much;
		tail.xRot += (0.1F - tail.xRot) * much;
	}

	/** Belly on the ground, front legs out before it, hind legs folded along the flanks, the tail laid flat. */
	private void lie(float much) {
		body.y += (legs - 1.3F) * much;
		neck.xRot += 0.15F * much;
		head.xRot -= 0.1F * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += (legs - 1.05F) * much;
			leg.xRot = Mth.lerp(much, leg.xRot, -Mth.HALF_PI);
			leg.yScale = 1 - 0.25F * much;
		}
		leftHind.x += 1.3F * much;
		rightHind.x -= 1.3F * much;
		leftHind.yRot -= 0.12F * much;
		rightHind.yRot += 0.12F * much;
		leftHind.z -= 0.4F * much;
		rightHind.z -= 0.4F * much;
		tail.xRot = Mth.lerp(much, tail.xRot, -0.48F);
		tail.yRot += 0.5F * much;
	}
}
