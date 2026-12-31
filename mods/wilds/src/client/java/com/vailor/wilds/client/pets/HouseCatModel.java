package com.vailor.wilds.client.pets;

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

/**
 * The cat of the game in four breeds. They share its size and walk, and differ in ears, tail and fur.
 * Kittens have a big head on a small body. Texture positions match cat() in art/new_pets.py.
 */
public final class HouseCatModel extends PetModel {
	private static final float KITTENS_HEAD = 1.5F;
	private static final float KITTENS_TAIL = 0.8F;
	private static final float KITTENS_BACK = 0.75F;

	/** How the ears stand. */
	private enum Ears {
		SMALL, TUFTED, LARGE, FOLDED
	}

	/** @param ruff the width of a mane under the chin, or 0 */
	private record Build(int width, int height, int length, int headWidth, int headHeight, int ruff, Ears ears, int tail, int tip) {
	}

	private static final Build MAINE_COON = new Build(5, 7, 16, 5, 4, 7, Ears.TUFTED, 2, 3);
	private static final Build SPHYNX = new Build(4, 5, 16, 5, 4, 0, Ears.LARGE, 1, 1);
	private static final Build BENGAL = new Build(4, 6, 16, 5, 4, 0, Ears.SMALL, 1, 1);
	private static final Build SCOTTISH_FOLD = new Build(6, 7, 14, 6, 5, 0, Ears.FOLDED, 2, 2);

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public HouseCatModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		// Not named "tail": a cat does not wag it when it is glad.
		tail = root.getChild("tail_base");
		tip = tail.getChild("tail_tip");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	public static LayerDefinition createMaineCoon() {
		return create(MAINE_COON);
	}

	public static LayerDefinition createSphynx() {
		return create(SPHYNX);
	}

	public static LayerDefinition createBengal() {
		return create(BENGAL);
	}

	public static LayerDefinition createScottishFold() {
		return create(SCOTTISH_FOLD);
	}

	private static LayerDefinition create(Build b) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// The body turns about its hips. On bare skin the shoulders would show as long front legs, so there the body covers them.
		CubeDeformation stout = b.ears == Ears.LARGE ? new CubeDeformation(0.25F, 0, 0) : CubeDeformation.NONE;
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-b.width / 2F, -6, -14, b.width, b.height, b.length, stout), PartPose.offset(0, 20, 7));
		if (b.ruff > 0) {
			body.addOrReplaceChild("ruff", CubeListBuilder.create()
					.texOffs(0, 24).addBox(-b.ruff / 2F, -6.6F, -14.9F, b.ruff, 7, 4), PartPose.ZERO);
		}
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(24, 24).addBox(-b.headWidth / 2F, 2 - b.headHeight, -3, b.headWidth, b.headHeight, 5)
				.texOffs(44, 0).addBox(-1.5F, 0, -4, 3, 2, 2), PartPose.offset(0, 15, -9));
		float crown = 2 - b.headHeight;
		for (int side = -1; side <= 1; side += 2) {
			PartDefinition ear = head.addOrReplaceChild(side > 0 ? "left_ear" : "right_ear", ear(b.ears, side < 0), switch (b.ears) {
				case SMALL, TUFTED -> PartPose.offset(side * 1.5F, crown, 0);
				case LARGE -> PartPose.offsetAndRotation(side * 1.9F, crown + 0.8F, 0, 0, side * -0.15F, side * 0.3F);
				case FOLDED -> PartPose.offsetAndRotation(side * 1.9F, crown + 0.1F, -1.4F, 0.35F, 0, side * 0.12F);
			});
			if (b.ears == Ears.TUFTED) {
				ear.addOrReplaceChild("tuft", CubeListBuilder.create().texOffs(56, 0).mirror(side < 0).addBox(-0.5F, -3, 0.5F, 1, 1, 0), PartPose.ZERO);
			}
			String name = side > 0 ? "left_" : "right_";
			float out = b.width / 2F - 0.85F;
			root.addOrReplaceChild(name + "front_leg", CubeListBuilder.create().texOffs(44, 12).mirror(side < 0)
					.addBox(-1, 0, 0, 2, 10, 2), PartPose.offset(side * (out + 0.05F), 14.1F, -5));
			root.addOrReplaceChild(name + "hind_leg", CubeListBuilder.create().texOffs(52, 12).mirror(side < 0)
					.addBox(-1, 0, 1, 2, 6, 2), PartPose.offset(side * (out - 0.05F), 18, b.length - 11));
		}
		PartDefinition tail = root.addOrReplaceChild("tail_base", CubeListBuilder.create()
				.texOffs(0, 36).addBox(-b.tail / 2F, -b.tail / 2F, -0.5F, b.tail, b.tail, 8),
				PartPose.offsetAndRotation(0, 14.4F + b.tail / 2F, b.length - 7.8F, -0.67F, 0, 0));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
				.texOffs(22, 36).addBox(-b.tip / 2F, -b.tip / 2F, -0.5F, b.tip, b.tip, b.ears == Ears.FOLDED ? 5 : 8),
				PartPose.offsetAndRotation(0, 0.02F, 7.2F, 0.8F, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static CubeListBuilder ear(Ears ears, boolean mirrored) {
		CubeListBuilder ear = CubeListBuilder.create().texOffs(44, 6).mirror(mirrored);
		return switch (ears) {
			case SMALL -> ear.addBox(-0.5F, -1, 0, 1, 1, 2);
			case TUFTED -> ear.addBox(-1, -2, 0, 2, 2, 1);
			case LARGE -> ear.addBox(-1, -3, 0, 2, 3, 1);
			case FOLDED -> ear.addBox(-1, -0.6F, -1.5F, 2, 1, 2);
		};
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		PetRenderState lying = new PetRenderState();
		lying.lying = true;
		lying.rest = 1;
		poses.put("lying", lying);
		PetRenderState reaching = new PetRenderState();
		reaching.posing = true;
		poses.put("reaching", reaching);
		PetRenderState happy = new PetRenderState();
		happy.cheer = 1;
		poses.put("happy", happy);
		return poses;
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (state.isBaby) {
			head.xScale = head.yScale = head.zScale = KITTENS_HEAD;
			head.y -= 1;
			tail.xScale = tail.yScale = tail.zScale = KITTENS_TAIL;
			// And a short back.
			body.zScale = KITTENS_BACK;
			for (ModelPart part : new ModelPart[] {body, tail, leftHind, rightHind}) {
				part.z -= 14 * (1 - KITTENS_BACK);
			}
		}
		look(head, state);
		float still = 1 - Math.min(1, state.walkAnimationSpeed);
		walk(state, 1, leftFront, rightFront, leftHind, rightHind);
		tip.xRot += Mth.cos(state.walkAnimationPos) * 0.6F * state.walkAnimationSpeed;
		tip.yRot += Mth.sin(state.ageInTicks * 0.07F + state.phase) * 0.22F * still;
		head.xRot += 0.3F * state.bite;
		if (state instanceof PetRenderState pet && pet.lying) {
			curlUp(state.rest);
		} else if (state.rest > 0) {
			sit(state.rest);
			reach(state, state.rest);
		} else {
			// Tail straight up: a cat that is glad to see you.
			tail.xRot += 2 * state.cheer * (1 - Math.min(1, state.walkAnimationSpeed));
			tip.xRot -= 0.5F * state.cheer * still;
			reach(state, 0);
		}
	}

	/** One paw in the water, or at whatever it plays with. */
	private void reach(AnimalRenderState state, float sitting) {
		if (isPosing(state)) {
			float dip = Mth.sin(state.ageInTicks * 0.35F);
			rightFront.xRot -= 0.9F + dip * 0.5F;
			head.xRot += 0.55F;
			head.y += 1 - sitting;
		}
	}

	private void sit(float much) {
		body.xRot -= 0.78F * much;
		body.y += 4.2F * much;
		body.z -= 3.5F * much;
		head.y -= 3.4F * much;
		head.z += 1.4F * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront}) {
			// Close together under the chest.
			leg.x = Mth.lerp(much, leg.x, Math.signum(leg.x) * 1.05F);
			leg.z -= 1.8F * much;
		}
		for (ModelPart leg : new ModelPart[] {leftHind, rightHind}) {
			leg.xRot -= Mth.HALF_PI * much;
			leg.y += 3 * much;
			leg.z -= 4 * much;
		}
		tail.y += 7.6F * much;
		tail.z -= 2.6F * much;
		tail.xRot += 0.6F * much;
		tip.xRot -= 0.7F * much;
		tip.yRot += 0.5F * much;
	}

	private void curlUp(float much) {
		body.y += 3.95F * much;
		head.y += 4.8F * much;
		head.z += 1.2F * much;
		head.yRot += 0.45F * much;
		head.zRot += 0.12F * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront}) {
			leg.xRot -= Mth.HALF_PI * much;
			leg.y += 7.9F * much;
			leg.z += 3.4F * much;
		}
		for (ModelPart leg : new ModelPart[] {leftHind, rightHind}) {
			leg.xRot -= Mth.HALF_PI * much;
			leg.y += 3 * much;
			leg.z -= 1.5F * much;
		}
		tail.y += 7.4F * much;
		tail.x += 1.2F * much;
		tail.z -= 0.8F * much;
		tail.xRot += 0.67F * much;
		tail.yRot += 1.9F * much;
		tip.xRot -= 0.8F * much;
		tip.yRot += 1 * much;
	}
}
