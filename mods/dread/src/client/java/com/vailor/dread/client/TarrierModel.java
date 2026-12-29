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
 * Bundles of reeds stacked askew on three unequal stilts. A neck like a gallows arches over the top
 * and hangs a long mask out in front; one great arm props it up on one side and a withered one is
 * tucked against the other. Standing, only the loose reeds stir, so it passes for something left there.
 */
final class TarrierModel extends EntityModel<TarrierRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("tarrier"), "main");
	private static final float TO_RADIANS = (float) (Math.PI / 180);
	private static final float THIRD_OF_A_TURN = (float) (Math.PI * 2 / 3);

	private final ModelPart hips;
	private final ModelPart lowerTrunk;
	private final ModelPart upperTrunk;
	private final ModelPart neck;
	private final ModelPart crook;
	private final ModelPart mask;
	private final ModelPart fringe;
	private final ModelPart crest;
	private final ModelPart skirt;
	private final ModelPart prop;
	private final ModelPart propFore;
	private final ModelPart withered;
	private final Stilt left;
	private final Stilt right;
	private final Stilt back;

	private record Stilt(ModelPart thigh, ModelPart shank) {
		private static Stilt of(ModelPart hips, String name) {
			ModelPart thigh = hips.getChild(name);
			return new Stilt(thigh, thigh.getChild("shank"));
		}

		/** Snatches the foot up and sets it down again, and stands on it for the rest of the beat. */
		private void step(float beat, float reach) {
			float lift = Math.max(0, Mth.sin(beat)) * reach;
			float swing = Mth.cos(beat) * reach;
			thigh.xRot += -0.7F * lift + 0.22F * swing;
			shank.xRot += 0.95F * lift;
		}
	}

	TarrierModel(ModelPart root) {
		super(root);
		hips = root.getChild("hips");
		skirt = hips.getChild("skirt");
		lowerTrunk = hips.getChild("lower_trunk");
		upperTrunk = lowerTrunk.getChild("upper_trunk");
		crest = upperTrunk.getChild("crest");
		neck = upperTrunk.getChild("neck");
		crook = neck.getChild("crook");
		mask = crook.getChild("mask");
		fringe = mask.getChild("fringe");
		prop = upperTrunk.getChild("prop");
		propFore = prop.getChild("forearm");
		withered = upperTrunk.getChild("withered");
		left = Stilt.of(hips, "left_stilt");
		right = Stilt.of(hips, "right_stilt");
		back = Stilt.of(hips, "back_stilt");
	}

	/** The ground is y = 24 and up is negative. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var hips = mesh.getRoot().addOrReplaceChild("hips", box(0, 0, -3.5F, -2, -3, 7, 5, 6), at(0, 4, 2, 0.1F, 0.2F, 0.12F));
		hips.addOrReplaceChild("skirt", box(96, 16, -4.5F, 0, -3.5F, 9, 8, 7), at(0.5F, 0, 0, 0.1F, 0, -0.15F));

		var lower = hips.addOrReplaceChild("lower_trunk", box(26, 0, -3, -10, -2.5F, 6, 10, 5), at(-1, -1, 0, 0.2F, 0, 0.3F));
		var upper = lower.addOrReplaceChild("upper_trunk", box(48, 0, -4, -8, -3, 8, 9, 6), at(0.5F, -8, 0.5F, 0.25F, -0.2F, -0.65F));
		upper.addOrReplaceChild("crest", box(56, 16, -4, -9, 0, 8, 9, 0), at(1, -7, 2, -0.7F, 0.3F, 0.35F));
		upper.addOrReplaceChild("crest_side", box(56, 16, -4, -9, 0, 8, 9, 0), at(-3, -5, 0, -0.3F, 1.2F, -0.9F));

		var neck = upper.addOrReplaceChild("neck", box(76, 0, -1.5F, -10, -1.5F, 3, 10, 3), at(0, -5, 0, -0.15F, 0, 0.35F));
		var crook = neck.addOrReplaceChild("crook", box(88, 0, -1.5F, -9, -1.5F, 3, 9, 3), at(0, -9, 0, 1.7F, 0, 0.1F));
		crook.addOrReplaceChild("knot", box(84, 16, -2, -1.5F, -2, 3, 3, 3), at(0.5F, 0, 0.5F, 0.6F, 0.4F, 0));
		var mask = crook.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(116, 0).addBox(-0.5F, -1, -0.5F, 1, 3, 1)
				.texOffs(100, 0).addBox(-2.5F, 1, -2, 5, 12, 3), at(0, -8, -1, -1.95F, 0, 0.28F));
		mask.addOrReplaceChild("fringe", box(72, 16, -3, 0, 0, 6, 10, 0), at(0, 1, 1.5F, 0.35F, 0, 0));

		var prop = upper.addOrReplaceChild("prop", box(0, 16, -1.5F, -1, -1.5F, 3, 13, 3), at(4, -5, -1, -0.7F, 0, -0.4F));
		prop.addOrReplaceChild("elbow", box(84, 16, -1.5F, -1.5F, -1.5F, 3, 3, 3), at(0, 12, 0, 0.7F, 0.5F, 0));
		var forearm = prop.addOrReplaceChild("forearm", box(12, 16, -1, 0, -1, 2, 16, 2), at(0, 12, 0, 0.35F, 0, 1.0F));
		claw(forearm, "claw_front", -0.8F, 0);
		claw(forearm, "claw_in", 0.4F, 0.7F);
		claw(forearm, "claw_out", 0.4F, -0.7F);
		var withered = upper.addOrReplaceChild("withered", box(24, 16, -1, 0, -1, 2, 7, 2), at(-4, -5, -2, -0.5F, 0, 0.75F));
		withered.addOrReplaceChild("hook", box(32, 16, -1, 0, -1, 2, 6, 2), at(0, 6.5F, 0, -1.6F, 0, -0.6F));

		stilt(hips, "left_stilt", at(3, 1, -2, -0.5F, 0, -1.15F), at(0, 9.5F, 0, 0.5F, 0, 1.15F));
		stilt(hips, "right_stilt", at(-3, 1, -1, -0.15F, 0, 0.95F), at(0, 9.5F, 0, 0.15F, 0, -1.2F));
		stilt(hips, "back_stilt", at(0.5F, 1, 2.5F, 1.05F, 0, -0.1F), at(0, 9.5F, 0, -1.0F, 0, 0));
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void stilt(PartDefinition hips, String name, PartPose hip, PartPose knee) {
		var thigh = hips.addOrReplaceChild(name, box(40, 16, -1, 0, -1, 2, 10, 2), hip);
		thigh.addOrReplaceChild("knee", box(84, 16, -1.5F, -1.5F, -1.5F, 3, 3, 3), at(0, 9.5F, 0, 0.5F, 0.6F, 0.2F));
		thigh.addOrReplaceChild("shank", box(48, 16, -1, 0, -1, 2, 15, 2), knee);
	}

	private static void claw(PartDefinition forearm, String name, float x, float z) {
		forearm.addOrReplaceChild(name, box(20, 16, -0.5F, 0, -0.5F, 1, 5, 1), at(0, 15, 0, x, 0, z));
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(TarrierRenderState state) {
		super.setupAnim(state);
		// The whole neck carries the gaze: the mask alone would only spin on its cord.
		neck.yRot += state.yRot * TO_RADIANS * 0.5F;
		mask.yRot += state.yRot * TO_RADIANS * 0.5F;
		mask.xRot += state.xRot * TO_RADIANS * 0.6F;
		stir(state.ageInTicks);
		lurch(state.walkAnimationPos * 0.55F, Math.min(state.walkAnimationSpeed, 1));
		strike(state.strike);
		Footing.raise(hips);
	}

	/** Wind in dead reeds. Nothing that could be called a movement of its own. */
	private void stir(float age) {
		float wind = Mth.sin(age * 0.05F) * 0.6F + Mth.sin(age * 0.13F) * 0.4F;
		fringe.xRot += wind * 0.06F;
		crest.xRot += wind * 0.05F;
		skirt.zRot += wind * 0.015F;
	}

	/** Three feet, three beats. It falls onto each one in turn and the top of it arrives late. */
	private void lurch(float stride, float reach) {
		left.step(stride, reach);
		right.step(stride + THIRD_OF_A_TURN, reach);
		back.step(stride + 2 * THIRD_OF_A_TURN, reach);
		hips.zRot += Mth.sin(stride) * 0.12F * reach;
		hips.xRot += Mth.sin(stride + THIRD_OF_A_TURN) * 0.1F * reach;
		upperTrunk.zRot -= Mth.sin(stride - 0.9F) * 0.2F * reach;
		mask.zRot += Mth.sin(stride - 1.6F) * 0.45F * reach;
		mask.xRot += Mth.sin(stride - 1.2F) * 0.25F * reach;
		float plant = Mth.sin(stride + 0.6F) * reach;
		prop.xRot += plant * 0.45F;
		propFore.xRot -= Math.max(0, plant) * 0.6F;
	}

	/** The arch lets go: the neck whips down and forward while the great arm comes over the top. */
	private void strike(float strike) {
		if (strike <= 0) {
			return;
		}
		float blow = Mth.sin(Mth.sqrt(strike) * (float) Math.PI);
		lowerTrunk.xRot += 0.35F * blow;
		neck.xRot += 0.75F * blow;
		crook.xRot -= 0.9F * blow;
		mask.xRot -= 0.5F * blow;
		prop.xRot -= 1.7F * blow;
		propFore.xRot -= 0.5F * blow;
		withered.xRot -= 1.2F * blow;
	}
}
