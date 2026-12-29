package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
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
 * A pale thing slung low between limbs that bend above its own back. The parts it kept do not match:
 * a fleece on the shoulders, one hoofed leg and one trotter, a single ear, a cow's empty face hanging
 * from its side. Where its own face should be is a seam, and the head opens along it.
 */
final class SemblantModel extends EntityModel<SemblantRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("semblant"), "main");
	private static final float TO_RADIANS = (float) (Math.PI / 180);

	private final ModelPart chest;
	private final ModelPart waist;
	private final ModelPart rump;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftJaw;
	private final ModelPart rightJaw;
	private final ModelPart ear;
	private final ModelPart face;
	private final ModelPart tail;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	/** Two bones: one up and out from the body, one down to the ground. */
	private record Limb(ModelPart upper, ModelPart lower) {
		private static Limb of(ModelPart body, String name) {
			ModelPart upper = body.getChild(name);
			return new Limb(upper, upper.getChild("lower"));
		}
	}

	SemblantModel(ModelPart root) {
		super(root);
		chest = root.getChild("chest");
		waist = chest.getChild("waist");
		rump = waist.getChild("rump");
		neck = chest.getChild("neck");
		head = neck.getChild("head");
		leftJaw = head.getChild("left_jaw");
		rightJaw = head.getChild("right_jaw");
		ear = leftJaw.getChild("ear");
		face = waist.getChild("empty_face");
		tail = rump.getChild("tail");
		leftArm = Limb.of(chest, "left_arm");
		rightArm = Limb.of(chest, "right_arm");
		leftLeg = Limb.of(rump, "left_leg");
		rightLeg = Limb.of(rump, "right_leg");
	}

	/** The ground is y = 24 and up is negative. It faces north, towards negative z. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var chest = mesh.getRoot().addOrReplaceChild("chest", box(0, 0, -4, -3, -5, 8, 7, 9), at(0, 14, -4, 0.15F, 0, 0.06F));
		chest.addOrReplaceChild("fleece", box(34, 0, -5, -3, -3, 10, 5, 6), at(-0.5F, -2, -2, 0.1F, 0.15F, -0.12F));
		chest.addOrReplaceChild("fleece_lump", box(66, 0, -2.5F, -2, -2, 5, 4, 4), at(3, -4, 1, 0.3F, 0.5F, 0.4F));

		var waist = chest.addOrReplaceChild("waist", box(84, 0, -2, -2, -1, 4, 4, 8), at(0, 0, 4, 0.12F, 0.12F, 0));
		waist.addOrReplaceChild("empty_face", box(108, 0, 0, 0, -3, 1, 9, 6), at(-2.5F, -1.5F, 3, 0.1F, 0, 0.3F));
		var rump = waist.addOrReplaceChild("rump", box(0, 16, -3.5F, -4, 0, 7, 7, 8), at(0, 0, 6, -0.15F, 0.1F, -0.1F));
		var tail = rump.addOrReplaceChild("tail", box(110, 16, -0.5F, 0, 0, 1, 6, 1), at(1, -3, 7.5F, 1.1F, 0, 0.2F));
		tail.addOrReplaceChild("tip", box(114, 16, -0.5F, 0, 0, 1, 5, 1), at(0, 5.5F, 0, -1.3F, 0, 0.7F));

		var neck = chest.addOrReplaceChild("neck", box(30, 16, -1.5F, -1.5F, -8, 3, 3, 8), at(0.5F, -1, -4, -0.2F, 0.1F, 0));
		var head = neck.addOrReplaceChild("head", box(52, 16, -1.5F, -1.5F, -3, 3, 4, 4), at(0, 0, -7, 0.4F, -0.1F, 0.18F));
		var left = head.addOrReplaceChild("left_jaw", box(66, 16, 0, -3, -9, 3, 6, 9), at(0, 0, -1, 0, -0.04F, 0));
		left.addOrReplaceChild("ear", box(102, 16, 0, -1, -0.5F, 5, 3, 1), at(2.5F, -2, -2, 0, -0.3F, 0.55F));
		head.addOrReplaceChild("right_jaw", box(66, 31, -3, -3, -9, 3, 6, 9), at(0, 0.5F, -1, 0, 0.04F, 0))
				.addOrReplaceChild("horn", box(102, 20, -1, -4, -1, 2, 4, 2), at(-2, -2.5F, -2, 0.3F, 0, -0.6F));

		arm(chest, "left_arm", at(3.5F, -1, -3, 0.55F, 0, -2.45F), at(0, 9, 0, 0.35F, 0, 2.3F));
		arm(chest, "right_arm", at(-3.5F, -1, -2, 0.3F, 0, 2.2F), at(0, 9, 0, 0.1F, 0, -2.05F));
		var hoofed = rump.addOrReplaceChild("left_leg", box(36, 32, -1.5F, 0, -1.5F, 3, 8, 3), at(3, -1, 5, -0.5F, 0, -2.0F));
		hoofed.addOrReplaceChild("lower", CubeListBuilder.create().texOffs(48, 32).addBox(-1, 0, -1, 2, 13, 2)
				.texOffs(56, 32).addBox(-1.5F, 13, -2, 3, 3, 3), at(0, 7.5F, 0, 0.05F, 0, 1.95F));
		var trotter = rump.addOrReplaceChild("right_leg", box(96, 32, -2, 0, -2, 4, 7, 4), at(-3, -1, 5, 0.2F, 0, 1.65F));
		trotter.addOrReplaceChild("lower", CubeListBuilder.create().texOffs(112, 32).addBox(-1.5F, 0, -1.5F, 3, 13, 3)
				.texOffs(96, 43).addBox(-1.5F, 12.5F, -2.5F, 3, 2, 4), at(0, 6.5F, 0, -0.45F, 0, -1.55F));
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void arm(PartDefinition chest, String name, PartPose shoulder, PartPose elbow) {
		var upper = chest.addOrReplaceChild(name, box(0, 32, -1.5F, -1, -1.5F, 3, 11, 3), shoulder);
		var lower = upper.addOrReplaceChild("lower", box(12, 32, -1, -1, -1, 2, 18, 2), elbow);
		for (int i = 0; i < 4; i++) {
			lower.addOrReplaceChild("finger" + i, box(20, 32, -0.5F, 0, -0.5F, 1, 5, 1),
					at(-1.2F + i * 0.8F, 16, -0.5F, -1.5F, 0, 0.75F - i * 0.5F));
		}
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(SemblantRenderState state) {
		super.setupAnim(state);
		neck.yRot += state.yRot * TO_RADIANS * 0.5F;
		head.yRot += state.yRot * TO_RADIANS * 0.5F;
		neck.xRot += state.xRot * TO_RADIANS * 0.4F;
		fidget(state.ageInTicks);
		scuttle(state.walkAnimationPos * 0.7F, Math.min(state.walkAnimationSpeed, 1));
		strike(state.strike);
		fold(state.bent);
		Footing.raise(chest);
	}

	/** It cannot keep still in a body that does not fit: it breathes unevenly, and the seam works. */
	private void fidget(float age) {
		float breath = Mth.sin(age * 0.09F) + 0.4F * Mth.sin(age * 0.23F);
		chest.y += breath * 0.35F;
		waist.xRot += breath * 0.04F;
		leftArm.upper.zRot -= breath * 0.035F;
		rightArm.upper.zRot += breath * 0.035F;
		part(0.025F + 0.035F * Mth.sin(age * 0.17F));
		head.zRot += 0.25F * Mth.sin(age * 0.037F);
		// The one real ear flicks now and then, as an animal's would.
		float flick = Math.max(0, Mth.sin(age * 0.11F) - 0.9F) * 10;
		ear.zRot -= flick * Mth.sin(age * 1.9F) * 0.4F;
		face.zRot += breath * 0.05F;
	}

	/** The arms haul one after the other while both hind legs hop: two animals' gaits at once. */
	private void scuttle(float stride, float reach) {
		haul(leftArm, stride, reach, -1);
		haul(rightArm, stride + (float) Math.PI, reach, 1);
		float hop = Mth.sin(stride * 2);
		float lift = Math.max(0, hop) * reach;
		leftLeg.upper.xRot += Mth.cos(stride * 2) * 0.45F * reach;
		rightLeg.upper.xRot += Mth.cos(stride * 2 + 0.5F) * 0.45F * reach;
		leftLeg.lower.zRot += lift * 0.35F;
		rightLeg.lower.zRot -= lift * 0.35F;
		waist.xRot -= hop * 0.16F * reach;
		chest.zRot += Mth.sin(stride) * 0.16F * reach;
		chest.yRot += Mth.cos(stride) * 0.14F * reach;
		neck.yRot -= Mth.cos(stride) * 0.2F * reach;
		face.zRot += (0.3F + 0.3F * hop) * reach;
		tail.xRot += 0.5F * reach;
	}

	private static void haul(Limb arm, float beat, float reach, int side) {
		arm.upper.xRot += Mth.cos(beat) * 0.6F * reach;
		arm.lower.zRot -= side * Math.max(0, Mth.sin(beat)) * 0.5F * reach;
	}

	/** It rears off its hands and the head comes open. */
	private void strike(float strike) {
		if (strike <= 0) {
			return;
		}
		float blow = Mth.sin(Mth.sqrt(strike) * (float) Math.PI);
		chest.xRot -= 0.55F * blow;
		chest.y -= 2 * blow;
		waist.xRot += 0.5F * blow;
		neck.xRot -= 0.25F * blow;
		leftArm.upper.xRot -= 0.7F * blow;
		rightArm.upper.xRot -= 0.9F * blow;
		leftArm.lower.xRot -= 0.8F * blow;
		rightArm.lower.xRot -= 0.8F * blow;
		part(0.75F * blow);
	}

	private void part(float width) {
		leftJaw.yRot -= width;
		rightJaw.yRot += width;
	}

	/** Lies flat with its limbs drawn in, as it does inside a hide or under a low roof. */
	private void fold(float bent) {
		chest.y += 5F * bent;
		chest.xRot -= 0.1F * bent;
		waist.xRot -= 0.35F * bent;
		neck.xRot -= 0.3F * bent;
		leftArm.upper.zRot += 0.75F * bent;
		rightArm.upper.zRot -= 0.5F * bent;
		leftArm.lower.xRot -= 1.3F * bent;
		rightArm.lower.xRot -= 1.3F * bent;
		leftLeg.upper.zRot += 0.6F * bent;
		rightLeg.upper.zRot -= 0.3F * bent;
		leftLeg.lower.xRot -= 1.3F * bent;
		rightLeg.lower.xRot -= 0.9F * bent;
	}
}
