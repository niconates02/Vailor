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
 * Somebody wound up for burial who got up again: a long bundle of grave cloth, corded at the ankles, the
 * waist and the neck, with nothing under the cloth where a face would press through. Both arms are bound in
 * but one long hand, which carries a crooked pole with a lantern before it. The loose end trails behind.
 */
final class CortegeModel extends EntityModel<CortegeRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("cortege"), "main");
	private static final float TO_RADIANS = (float) (Math.PI / 180);
	private static final int TAILS = 3;

	private final ModelPart legs;
	private final ModelPart body;
	private final ModelPart chest;
	private final ModelPart head;
	private final ModelPart veil;
	private final ModelPart arm;
	private final ModelPart pole;
	private final ModelPart chain;
	private final ModelPart bound;
	private final ModelPart train;
	private final ModelPart trainEnd;
	private final ModelPart[] tails = new ModelPart[TAILS];

	CortegeModel(ModelPart root) {
		super(root);
		legs = root.getChild("legs");
		body = legs.getChild("body");
		chest = body.getChild("chest");
		head = chest.getChild("head");
		veil = head.getChild("veil");
		arm = chest.getChild("arm");
		pole = arm.getChild("pole");
		chain = pole.getChild("crook").getChild("chain");
		bound = chest.getChild("bound");
		train = legs.getChild("train");
		trainEnd = train.getChild("end");
		for (int i = 0; i < TAILS; i++) {
			tails[i] = head.getChild("tail" + i);
		}
	}

	/** The ground is y = 24 and it faces negative z. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var legs = mesh.getRoot().addOrReplaceChild("legs", box(0, 0, -3, 0, -2.5F, 6, 12, 5), at(0, 11.5F, 0, 0, 0, 0));
		legs.addOrReplaceChild("ankles", box(0, 17, -3.5F, 0, -3, 7, 1, 6), at(0, 9, 0, 0, 0, 0.05F));
		var train = legs.addOrReplaceChild("train", box(26, 17, -2.5F, 0, 0, 5, 1, 7), at(0, 8.5F, 2, -0.42F, 0, 0));
		train.addOrReplaceChild("end", box(50, 17, -2, 0, 0, 4, 1, 7), at(0, 0, 6.8F, 0.4F, 0.12F, 0));

		var body = legs.addOrReplaceChild("body", box(22, 0, -3.5F, -8, -2.5F, 7, 9, 5), at(0, 0, 0, 0.05F, 0, 0));
		body.addOrReplaceChild("waist", box(0, 24, -4, 0, -3, 8, 1, 6), at(0, -2, 0, 0.06F, 0, -0.08F));
		var chest = body.addOrReplaceChild("chest", box(46, 0, -4, -6, -3, 8, 7, 6), at(0, -7.5F, 0, 0.12F, 0, 0));
		// The other arm, bound flat under the cloth across the front.
		chest.addOrReplaceChild("bound", box(28, 26, -1.5F, 0, -1.5F, 3, 8, 3), at(3.6F, -4.5F, -1, -0.5F, 0, 0.9F))
				.addOrReplaceChild("hand", box(40, 26, -1, 0, -0.5F, 2, 9, 1), at(0, 6, 0, 0, 0, 0.2F));

		var head = chest.addOrReplaceChild("head", box(0, 31, -2.5F, -8, -3, 5, 8, 6), at(0, -5.5F, -0.5F, 0.12F, 0, 0));
		head.addOrReplaceChild("neck", box(22, 37, -3, 0, -3.5F, 6, 1, 7), at(0, -1.2F, 0, 0, 0, 0.06F));
		// The end of the winding, knotted on the crown and falling over the front.
		head.addOrReplaceChild("knot", box(48, 26, -1.5F, -2, -1.5F, 3, 2, 3), at(0.3F, -7.6F, 0.5F, 0.3F, 0.5F, 0.1F));
		head.addOrReplaceChild("veil", box(60, 26, -3, 0, -0.5F, 6, 9, 1), at(0, -8.3F, -3.2F, 0.1F, 0, 0));
		for (int i = 0; i < TAILS; i++) {
			head.addOrReplaceChild("tail" + i, box(74 + 6 * i, 26, -1, 0, -0.5F, 2, 9 + 3 * i, 1), at(-2 + 2 * i, -6, 3.2F, 0.16F, 0, 0.12F * (1 - i)));
		}
		carrier(chest);
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void carrier(PartDefinition chest) {
		var arm = chest.addOrReplaceChild("arm", box(48, 36, -1.5F, -1, -1.5F, 3, 9, 3), at(-4, -4, 0, -1.1F, 0.1F, 0.1F));
		arm.addOrReplaceChild("hand", box(60, 37, -1, 0, -1, 2, 5, 2), at(0, 7.5F, 0, -0.2F, 0, 0));
		// Held upright whatever the arm does: setupAnim undoes the turns before it.
		var pole = arm.addOrReplaceChild("pole", box(100, 0, -0.5F, -17, -0.5F, 1, 32, 1), at(0, 11, -0.5F, 1, 0, -0.1F));
		var crook = pole.addOrReplaceChild("crook", box(104, 0, -0.5F, -4, -0.5F, 1, 4, 1), at(0, -16.5F, 0, 0.7F, 0, 0));
		crook.addOrReplaceChild("tip", box(104, 6, -0.5F, -5, -0.5F, 1, 5, 1), at(0, -3.6F, 0, 1.0F, 0, 0));
		var chain = crook.addOrReplaceChild("chain", box(108, 0, -0.5F, 0, -0.5F, 1, 3, 1), at(0, -5.6F, -4.4F, -0.7F, 0, 0));
		chain.addOrReplaceChild("cap", box(108, 5, -1.5F, 0, -1.5F, 3, 1, 3), at(0, 2.8F, 0, 0, 0, 0));
		chain.addOrReplaceChild("lamp", box(108, 10, -2, 0, -2, 4, 5, 4), at(0, 3.8F, 0, 0, 0, 0));
		chain.addOrReplaceChild("foot", box(108, 20, -2.5F, 0, -2.5F, 5, 1, 5), at(0, 8.8F, 0, 0, 0, 0));
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(CortegeRenderState state) {
		super.setupAnim(state);
		float walking = Math.min(state.walkAnimationSpeed * 2.5F, 1);
		bow(state.stoop * (1 - 0.7F * state.turned), state.lean);
		pace(state.walkAnimationPos * 0.9F, walking);
		head.yRot += state.yRot * TO_RADIANS * 0.7F;
		hang(state.ageInTicks, walking);
		turn(state.turned);
		reach(state.reach <= 0 ? 0 : Mth.sin(Mth.sqrt(state.reach) * (float) Math.PI));
		// Whatever the body does, the loose cloth and the lantern hang, and the pole stands.
		float bowed = legs.xRot + body.xRot + chest.xRot + head.xRot;
		veil.xRot -= 0.9F * bowed;
		for (ModelPart tail : tails) {
			tail.xRot -= Math.max(0, bowed - 0.25F);
		}
		pole.xRot = 0.07F - (legs.xRot + body.xRot + chest.xRot + arm.xRot);
		pole.zRot = -(body.zRot + chest.zRot + arm.zRot + legs.zRot) - 0.04F;
	}

	private void bow(float stoop, float lean) {
		body.xRot += 0.18F * stoop;
		chest.xRot += 0.26F * stoop;
		head.xRot += 0.35F * stoop;
		// The lower the shoulder, the higher the hand holds.
		pole.y -= 4 * (stoop - 0.4F);
		body.zRot += 0.07F * lean;
		head.zRot += 0.16F * lean;
	}

	/** Bound at the ankles, it cannot stride: it rocks from side to side, and the cloth comes after. */
	private void pace(float stride, float walking) {
		float rock = Mth.sin(stride) * walking;
		legs.zRot += 0.05F * rock;
		legs.yRot += 0.1F * rock;
		body.zRot -= 0.08F * rock;
		chest.yRot -= 0.08F * rock;
		head.zRot -= 0.05F * Mth.sin(stride - 0.6F) * walking;
		train.yRot -= 0.16F * Mth.sin(stride - 0.8F) * walking;
		trainEnd.yRot -= 0.25F * Mth.sin(stride - 1.6F) * walking;
	}

	/** Nothing about it moves but what hangs from it. */
	private void hang(float age, float walking) {
		float sway = 0.03F + 0.09F * walking;
		chain.xRot += sway * Mth.sin(age * 0.11F);
		chain.zRot += sway * Mth.cos(age * 0.09F);
		veil.xRot += 0.02F * Mth.sin(age * 0.05F) - 0.05F * walking;
		for (int i = 0; i < TAILS; i++) {
			tails[i].xRot += 0.08F * walking + 0.03F * Mth.sin(age * 0.06F + i * 2);
		}
	}

	/** The head comes up, too far to one side, and the lantern is held out to see by. */
	private void turn(float turned) {
		head.xRot -= 0.3F * turned;
		head.zRot += 0.38F * turned;
		veil.xRot -= 0.1F * turned;
		arm.xRot -= 0.45F * turned;
		arm.yRot -= 0.25F * turned;
		pole.y -= 1.5F * turned;
	}

	/** The bound arm works itself loose. */
	private void reach(float reach) {
		bound.xRot -= 1.1F * reach;
		bound.zRot -= 0.85F * reach;
		chest.xRot += 0.2F * reach;
		chest.yRot += 0.35F * reach;
	}
}
