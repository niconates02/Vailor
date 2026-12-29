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
 * Lath and plaster on a frame too long for any room. The shoulders are a beam, the arms hang from its
 * ends down to the floor, and it goes on its knuckles. Its face is the panel of an old door, hung on one
 * edge: shut while it waits outside, and open, with nothing behind it, once it is in.
 */
final class LatchwightModel extends EntityModel<LatchwightRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("latchwight"), "main");
	private static final float TO_RADIANS = (float) (Math.PI / 180);

	private final ModelPart hips;
	private final ModelPart waist;
	private final ModelPart chest;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart panel;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	/** Two long bones and what is at the end of them. */
	private record Limb(ModelPart upper, ModelPart lower, ModelPart end, int side) {
		private static Limb of(ModelPart body, String name, int side) {
			ModelPart upper = body.getChild(name);
			ModelPart lower = upper.getChild("lower");
			return new Limb(upper, lower, lower.getChild("end"), side);
		}

		private void turn(float upperX, float upperZ, float lowerX, float lowerZ, float endX) {
			upper.xRot += upperX;
			upper.zRot += side * upperZ;
			lower.xRot += lowerX;
			lower.zRot += side * lowerZ;
			end.xRot += endX;
		}
	}

	LatchwightModel(ModelPart root) {
		super(root);
		hips = root.getChild("hips");
		waist = hips.getChild("waist");
		chest = waist.getChild("chest");
		neck = chest.getChild("neck");
		head = neck.getChild("head");
		panel = head.getChild("panel");
		leftArm = Limb.of(chest, "left_arm", 1);
		rightArm = Limb.of(chest, "right_arm", -1);
		leftLeg = Limb.of(hips, "left_leg", 1);
		rightLeg = Limb.of(hips, "right_leg", -1);
	}

	/** The pose here is its full height. The ground is y = 24 and it faces negative z. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var hips = mesh.getRoot().addOrReplaceChild("hips", box(0, 0, -3, -3, -2, 6, 5, 4), at(0, 4, 5, 0.1F, 0, 0));
		var waist = hips.addOrReplaceChild("waist", box(0, 9, -2, -12, -1.5F, 4, 12, 3), at(0, -2, 0, 0.15F, 0, 0.05F));
		var chest = waist.addOrReplaceChild("chest", box(20, 0, -4, -10, -2.5F, 8, 11, 5), at(0, -11, 0, 0.45F, 0, -0.03F));
		chest.addOrReplaceChild("beam", box(46, 0, -10, -2, -2, 20, 4, 4), at(0, -9, 0, 0, 0, 0.07F));
		// Loose laths that stick out where the plaster has come away.
		chest.addOrReplaceChild("lath_left", box(14, 9, -0.5F, 0, 0, 1, 9, 1), at(3, -8, 2, 0.16F, 0, -0.25F));
		chest.addOrReplaceChild("lath_right", box(14, 9, -0.5F, 0, 0, 1, 9, 1), at(-2, -7, 2, 0.1F, 0, 0.3F));

		var neck = chest.addOrReplaceChild("neck", box(46, 8, -1, -7, -1, 2, 8, 2), at(0, -9, -1, 0.95F, 0, 0));
		var head = neck.addOrReplaceChild("head", box(54, 8, -4, -4, -1, 8, 13, 2), at(0, -6.5F, 0, -1.45F, 0, 0.06F));
		panel(head);

		arm(chest, "left_arm", 1);
		arm(chest, "right_arm", -1);
		leg(hips, "left_leg", 1);
		leg(hips, "right_leg", -1);
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Hung on its right edge, and a little larger than what it covers. */
	private static void panel(PartDefinition head) {
		var panel = head.addOrReplaceChild("panel", box(76, 8, 0, -7.5F, -1, 10, 15, 1), at(-5, 2.5F, -1, 0, 0, 0));
		panel.addOrReplaceChild("knob", box(100, 8, -1, -1, -1.5F, 2, 2, 2), at(8.5F, 1.5F, -1, 0, 0, 0));
	}

	private static void arm(PartDefinition chest, String name, int side) {
		var upper = chest.addOrReplaceChild(name, box(0, 26, -1.5F, -1.5F, -1.5F, 3, 18, 3),
				at(side * 9.5F, -9, 0, -0.35F, 0, side * -0.22F));
		var lower = upper.addOrReplaceChild("lower", box(12, 26, -1, -1, -1, 2, 18, 2), at(0, 16.5F, 0, -0.35F, 0, side * 0.25F));
		var hand = lower.addOrReplaceChild("end", box(20, 26, -2, 0, -1, 4, 4, 2), at(0, 16.5F, 0, 0.3F, 0, 0));
		// Two bones to a finger: it stands on the joint between them.
		for (int i = 0; i < 4; i++) {
			var finger = hand.addOrReplaceChild("finger" + i, box(32, 26, -0.5F, 0, -0.5F, 1, 5, 1),
					at(-1.5F + i, 3.5F, 0, -0.25F, 0, 0.16F * (1.5F - i)));
			finger.addOrReplaceChild("tip", box(36, 26, -0.5F, 0, -0.5F, 1, 5, 1), at(0, 4.5F, 0, 1.75F, 0, 0));
		}
	}

	private static void leg(PartDefinition hips, String name, int side) {
		var thigh = hips.addOrReplaceChild(name, box(40, 26, -1.5F, 0, -1.5F, 3, 12, 3), at(side * 2.5F, 1, 0, -1.05F, side * -0.25F, 0));
		var shank = thigh.addOrReplaceChild("lower", box(52, 26, -1, 0, -1, 2, 15, 2), at(0, 11, 0, 1.5F, 0, 0));
		shank.addOrReplaceChild("end", box(60, 26, -1.5F, 0, -4, 3, 1, 5), at(0, 14, 0, -0.55F, 0, 0));
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(LatchwightRenderState state) {
		super.setupAnim(state);
		fold(state.bend);
		settle(state.ageInTicks);
		head.yRot += state.yRot * TO_RADIANS * 0.6F;
		neck.yRot += state.yRot * TO_RADIANS * 0.3F;
		head.xRot += state.xRot * TO_RADIANS * 0.6F;
		haul(state.walkAnimationPos * 0.5F, Math.min(state.walkAnimationSpeed * 1.4F, 1));
		gape(state.agape, state.ageInTicks);
		float blow = state.strike <= 0 ? 0 : Mth.sin(Mth.sqrt(state.strike) * (float) Math.PI);
		slam(blow * state.agape);
		knock(state.strike, 1 - state.agape);
		Footing.plant(hips);
	}

	/** Down at the hips and flat in the back, with the elbows up behind it: what it takes to get under a lintel. */
	private void fold(float bend) {
		hips.xRot += 0.35F * bend;
		waist.xRot += 0.4F * bend;
		neck.xRot -= 0.7F * bend;
		head.xRot -= 0.1F * bend;
		leftLeg.turn(-0.6F * bend, 0, 0.25F * bend, 0, 0);
		rightLeg.turn(-0.6F * bend, 0, 0.25F * bend, 0, 0);
		leftArm.turn(0.2F * bend, 0, -1.55F * bend, 0, 0.3F * bend);
		rightArm.turn(0.3F * bend, 0, -1.65F * bend, 0, 0.3F * bend);
	}

	/** An old house at night: long stillness, and now and then something gives by a finger's breadth. */
	private void settle(float age) {
		float give = Math.max(0, Mth.sin(age * 0.045F) - 0.8F) * 5;
		chest.zRot += 0.05F * give;
		head.zRot -= 0.13F * give;
		waist.xRot += 0.012F * Mth.sin(age * 0.06F);
	}

	/** Both fists go down in front, and the rest is hauled up after them. */
	private void haul(float stride, float reach) {
		float pull = Mth.sin(stride);
		float lift = Math.max(0, Mth.cos(stride)) * reach;
		leftArm.turn(-0.4F * pull * reach - 0.15F * lift, 0.1F * lift, -0.35F * lift, 0, 0);
		rightArm.turn(-0.4F * Mth.sin(stride - 0.5F) * reach - 0.15F * lift, 0.1F * lift, -0.35F * lift, 0, 0);
		leftLeg.turn(0.35F * pull * reach, 0, 0.25F * (1 - pull) * reach, 0, 0);
		rightLeg.turn(0.35F * Mth.sin(stride + 0.7F) * reach, 0, 0.25F * (1 - pull) * reach, 0, 0);
		chest.xRot += 0.12F * pull * reach;
		head.xRot -= 0.12F * pull * reach;
		head.zRot += 0.1F * Mth.sin(stride * 0.5F) * reach;
	}

	/** Ajar at first and then wide, never quite at rest on its hinge. */
	private void gape(float agape, float age) {
		panel.yRot += agape * (1.25F + 0.12F * Mth.sin(age * 0.09F));
	}

	/** Both arms unfold from behind it and come together in front like a pair of shutters. */
	private void slam(float blow) {
		waist.xRot += 0.2F * blow;
		leftArm.turn(-2.6F * blow, 0.1F * blow, 1.5F * blow, 0.45F * blow, -0.7F * blow);
		rightArm.turn(-2.4F * blow, 0.1F * blow, 1.4F * blow, 0.45F * blow, -0.7F * blow);
		panel.yRot += 0.7F * blow;
	}

	/** One fist, held up beside its face, falls once. */
	private void knock(float strike, float outside) {
		if (strike <= 0) {
			return;
		}
		float raised = outside * Mth.sin(strike * (float) Math.PI);
		float rap = outside * Math.max(0, Mth.sin(strike * (float) Math.PI * 2 - 1));
		rightArm.turn(-1.15F * raised, 0, -0.9F * raised - 0.5F * rap, -0.3F * raised, 0.4F * rap);
	}
}
