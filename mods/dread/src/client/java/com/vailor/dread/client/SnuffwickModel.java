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
 * What is left of a great many candles: four or five of them run together into one lump, stood on nothing.
 * Their burnt wicks have grown long, hang over the rims and carry it about, an odd number of them, no two
 * alike, from candles of different heights. Two short ones still glow at the end, and it turns those to
 * whatever it wants.
 */
final class SnuffwickModel extends EntityModel<SnuffwickRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("snuffwick"), "main");
	private static final int LIMBS = 7;
	private static final int DRIPS = 5;
	private static final float TURN = (float) (Math.PI * 2);
	private static final float TO_RADIANS = (float) (Math.PI / 180);
	/** Which way each limb goes, in radians from the front; the candle it comes out of; how high it rises and how far it reaches out. */
	private static final float[] ROUND = {0.5F, 1.5F, 2.35F, 3.3F, 4.1F, 4.8F, 5.9F};
	private static final float[][] TOPS = {{0.5F, 8, 0.5F}, {-4, 11.5F, -1.5F}, {-4, 11.5F, -1.5F}, {-0.5F, 8, 1}, {3.5F, 13.5F, 2}, {3.5F, 13.5F, 2}, {2.5F, 15, -3}};
	private static final int[] RISE = {3, 2, 3, 4, 2, 3, 2};
	private static final int[] OVER = {6, 4, 5, 6, 5, 4, 4};

	private final ModelPart heap;
	private final ModelPart slump;
	private final ModelPart crown;
	private final ModelPart leftEye;
	private final ModelPart rightEye;
	private final ModelPart[] limbs = new ModelPart[LIMBS];
	private final ModelPart[] drips = new ModelPart[DRIPS];

	SnuffwickModel(ModelPart root) {
		super(root);
		heap = root.getChild("heap");
		slump = heap.getChild("slump");
		crown = heap.getChild("crown");
		leftEye = crown.getChild("left_eye");
		rightEye = crown.getChild("right_eye");
		for (int i = 0; i < LIMBS; i++) {
			limbs[i] = heap.getChild("limb" + i);
		}
		for (int i = 0; i < DRIPS; i++) {
			drips[i] = slump.getChild("drip" + i);
		}
	}

	/** The ground is y = 24, whichever way that is for it. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var heap = mesh.getRoot().addOrReplaceChild("heap", CubeListBuilder.create(), at(0, 0, 0, 0, 0, 0));
		var slump = heap.addOrReplaceChild("slump", box(0, 0, -3, 0, -3, 6, 11, 6), at(0, 8, 0.5F, 0, 0.35F, 0.04F));
		slump.addOrReplaceChild("left", box(24, 0, -2, 0, -2, 4, 8, 4), at(-3.4F, 3.6F, -2.2F, 0.05F, 0.3F, 0.08F));
		slump.addOrReplaceChild("right", box(40, 0, -2, 0, -2, 4, 6, 4), at(3.2F, 5.4F, 2.8F, -0.06F, -0.4F, -0.1F));
		slump.addOrReplaceChild("stub", box(24, 12, -1.5F, 0, -1.5F, 3, 5, 3), at(3, 6.8F, -2.6F, 0.04F, 0.2F, -0.05F));
		slump.addOrReplaceChild("foot", box(0, 17, -4, 0, -4, 8, 2, 8), at(0, 9.4F, 0, 0, 0.5F, 0.03F));
		var crown = heap.addOrReplaceChild("crown", CubeListBuilder.create(), at(0, 8.4F, -1, 0, 0, 0));
		eye(crown, "left_eye", at(1.4F, 0, -0.6F, 0.5F, -0.45F, 0.25F));
		eye(crown, "right_eye", at(-1.3F, 0, -0.4F, 0.95F, 0.4F, -0.2F));

		float[][] rim = {{-2.6F, -3.4F}, {1.4F, -3.6F}, {3.8F, 1}, {-3.6F, 2}, {0.4F, 3.8F}};
		for (int i = 0; i < DRIPS; i++) {
			int length = 2 + i % 3;
			slump.addOrReplaceChild("drip" + i, box(40 + 4 * i, 12, -0.5F, 0, -0.5F, 1, length, 1), at(rim[i][0], 10.8F, rim[i][1], 0, 0, 0));
		}
		for (int i = 0; i < LIMBS; i++) {
			limb(heap, i);
		}
		return LayerDefinition.create(mesh, 64, 48);
	}

	/** A bent wick with a spark at the end of it. */
	private static void eye(PartDefinition crown, String name, PartPose pose) {
		var stalk = crown.addOrReplaceChild(name, box(16, 28, -0.5F, -3, -0.5F, 1, 3, 1), pose);
		stalk.addOrReplaceChild("ember", box(20, 28, -0.5F, -1, -0.5F, 1, 1, 1), at(0, -3, 0, 0.5F, 0, 0));
	}

	/** Up out of its candle, over the rim, and down to the ground, however far that is. */
	private static void limb(PartDefinition heap, int i) {
		float[] top = TOPS[i];
		float lean = 0.35F;
		float bent = lean + 1.2F;
		float fallen = bent + 1.35F;
		var root = heap.addOrReplaceChild("limb" + i, CubeListBuilder.create(), at(top[0], top[1] + 0.4F, top[2], 0, ROUND[i], 0));
		var upper = root.addOrReplaceChild("upper", box(0, 28, -0.5F, -RISE[i], -0.5F, 1, RISE[i], 1), at(0, 0, 0, lean, 0, 0));
		var over = upper.addOrReplaceChild("over", box(4, 28, -0.5F, -OVER[i], -0.5F, 1, OVER[i], 1), at(0, -RISE[i] + 0.3F, 0, bent - lean, 0, 0));
		float height = 24 - top[1] - 0.4F + (RISE[i] - 0.3F) * Mth.cos(lean) + (OVER[i] - 0.3F) * Mth.cos(bent);
		int half = Math.round(height * 0.55F);
		var lower = over.addOrReplaceChild("lower", box(8, 28, -0.5F, -half, -0.5F, 1, half, 1), at(0, -OVER[i] + 0.3F, 0, fallen - bent, 0, 0));
		int rest = Math.max(1, Math.round(height + (half - 0.3F) * Mth.cos(fallen)));
		lower.addOrReplaceChild("end", box(12, 28, -0.5F, -rest, -0.5F, 1, rest, 1), at(0, -half + 0.3F, 0, 0.36F, 0, 0));
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(SnuffwickRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		sag(age);
		stare(state, age);
		ripple(state.walkAnimationPos * 0.9F, Math.min(state.walkAnimationSpeed * 2, 1), age);
		draw(state.draw, age);
		reach(state.strike);
		shrink(state.recoil);
	}

	/** Warm wax is never quite still. */
	private void sag(float age) {
		float breath = Mth.sin(age * 0.07F);
		slump.yScale += 0.05F * breath;
		slump.xScale -= 0.03F * breath;
		slump.zRot += 0.04F * Mth.sin(age * 0.05F);
		for (int i = 0; i < DRIPS; i++) {
			drips[i].yScale += 0.25F * Mth.sin(age * 0.04F + i * 1.7F);
		}
	}

	/** The two sparks move apart from each other, and both come to rest on you. */
	private void stare(SnuffwickRenderState state, float age) {
		crown.yRot += state.yRot * TO_RADIANS * 0.8F;
		crown.xRot += state.xRot * TO_RADIANS * 0.4F;
		leftEye.zRot += 0.12F * Mth.sin(age * 0.09F);
		rightEye.zRot += 0.12F * Mth.sin(age * 0.075F + 2);
	}

	/** The limbs step one after another all the way round, so that it seems to pour rather than walk. */
	private void ripple(float stride, float reach, float age) {
		for (int i = 0; i < LIMBS; i++) {
			float beat = stride + i * TURN * 3 / LIMBS;
			ModelPart upper = limbs[i].getChild("upper");
			ModelPart lower = upper.getChild("over").getChild("lower");
			float lift = Math.max(0, Mth.sin(beat)) * reach;
			upper.xRot -= 0.2F * lift;
			lower.xRot -= 0.3F * lift;
			lower.getChild("end").xRot += 0.7F * lift + 0.05F * Mth.sin(age * 0.06F + i * 2.1F);
			limbs[i].yRot += 0.3F * Mth.cos(beat) * reach * (Mth.sin(ROUND[i]) > 0 ? 1 : -1);
		}
		// What hangs, swings.
		slump.xRot += 0.09F * Mth.sin(stride + 0.8F) * reach;
		slump.zRot += 0.07F * Mth.cos(stride * 0.5F) * reach;
	}

	/** Drawing on a flame it hauls its body up, and the sparks lean out after the light. */
	private void draw(float draw, float age) {
		slump.xRot -= 0.2F * draw;
		slump.yScale += 0.12F * draw;
		crown.y -= draw;
		crown.yScale += 0.7F * draw;
		leftEye.xRot += (0.5F + 0.05F * Mth.sin(age * 1.3F)) * draw;
		rightEye.xRot += (0.2F + 0.05F * Mth.sin(age * 1.5F)) * draw;
		lift(0, 0.5F * draw);
		lift(LIMBS - 1, 0.35F * draw);
	}

	/** The wicks in front go up and out together. */
	private void reach(float strike) {
		if (strike > 0) {
			float blow = Mth.sin(Mth.sqrt(strike) * (float) Math.PI);
			lift(0, blow);
			lift(1, 0.7F * blow);
			lift(LIMBS - 1, blow);
			slump.xRot -= 0.25F * blow;
		}
	}

	private void lift(int limb, float by) {
		ModelPart upper = limbs[limb].getChild("upper");
		ModelPart over = upper.getChild("over");
		over.xRot -= 0.6F * by;
		over.getChild("lower").xRot -= 0.75F * by;
		over.getChild("lower").getChild("end").xRot += 0.5F * by;
	}

	/** From light it draws everything in. */
	private void shrink(float recoil) {
		heap.y += 2.5F * recoil;
		slump.yScale -= 0.25F * recoil;
		leftEye.xRot += 0.9F * recoil;
		rightEye.xRot += 0.7F * recoil;
		for (int i = 0; i < LIMBS; i++) {
			ModelPart over = limbs[i].getChild("upper").getChild("over");
			over.xRot += 0.3F * recoil;
			over.getChild("lower").xRot -= 0.75F * recoil;
			over.getChild("lower").getChild("end").xRot += 1.1F * recoil;
		}
	}
}
