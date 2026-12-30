package com.vailor.dread.client;

import static com.vailor.dread.client.Cut.at;
import static com.vailor.dread.client.WightBody.both;

import com.vailor.dread.DreadMod;
import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.client.Cut.Bone;
import com.vailor.dread.client.Cut.Box;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A frame too long for any room. The shoulders are a beam, the arms hang from its ends down to the floor, and it goes on its knuckles.
 * Its mouth is shut while it waits outside. Once it is in, the jaw drops a hand's breadth too low, on slack skin alone.
 */
final class FacedLatchwightModel extends WightModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("faced_latchwight"), "main");
	static final Cut CUT = cut();
	/** In pixels. */
	private static final float JAW_DROPS = 9;
	/** So much further its head hangs when it is bent: the skull is high, and a lintel is low. */
	private static final float HANGS = 4;
	private static final float SHUT = 0.02F;

	private final ModelPart hips;
	private final ModelPart waist;
	private final ModelPart chest;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart lowerTeeth;
	private final ModelPart gullet;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	FacedLatchwightModel(ModelPart root, Slot slot) {
		super(root, CUT, slot, "hips", List.of(List.of("hips", "waist", "chest", "left_arm", "lower", "end"),
				List.of("hips", "waist", "chest", "right_arm", "lower", "end"), List.of("hips", "left_leg", "lower", "end"), List.of("hips", "right_leg", "lower", "end")));
		hips = root.getChild("hips");
		waist = hips.getChild("waist");
		chest = waist.getChild("chest");
		neck = chest.getChild("neck");
		head = neck.getChild("head");
		jaw = head.getChild("jaw");
		lowerTeeth = jaw.getChild("teeth");
		gullet = head.getChild("gullet");
		leftArm = Limb.of(chest, "left_arm", 1);
		rightArm = Limb.of(chest, "right_arm", -1);
		leftLeg = Limb.of(hips, "left_leg", 1);
		rightLeg = Limb.of(hips, "right_leg", -1);
	}

	/** The pose here is its full height. */
	private static Cut cut() {
		var cut = new Cut();
		var hipsBox = Box.of("hips", -3, -3, -2, 6, 5, 4);
		var chestBox = Box.of("chest", -4, -10, -2.5F, 8, 11, 5);
		var hips = cut.root().bone("hips", at(0, 4, 5, 0.1F, 0, 0), hipsBox);
		var waist = hips.bone("waist", at(0, -2, 0, 0.15F, 0, 0.05F), Box.of("waist", -2, -12, -1.5F, 4, 12, 3));
		var chest = waist.bone("chest", at(0, -11, 0, 0.45F, 0, -0.03F), chestBox);
		chest.bone("beam", at(0, -9, 0, 0, 0, 0.07F), Box.of("beam", -10, -2, -2, 20, 4, 4));
		var neck = chest.bone("neck", at(0, -9, -1, 0.95F, 0, 0), Box.of("neck", -1.5F, -8, -1.5F, 3, 9, 3));
		var skull = Box.of("skull", -4, -9, -9, 8, 9, 8);
		var head = neck.bone("head", at(0, -6.5F, 0, -1.45F, 0, 0.06F), skull, Box.of("throat", -1.5F, -2, -4, 3, 4, 5), Box.of("nose", -1, -5, -10.6F, 2, 4, 2),
				both("brow", 1, -7, -9.6F, 3, 1, 1)[0], both("brow", 1, -7, -9.6F, 3, 1, 1)[1],
				both("cheekbone", 2.2F, -3, -9.7F, 2, 2, 3)[0], both("cheekbone", 2.2F, -3, -9.7F, 2, 2, 3)[1],
				both("ear", 4, -5, -5, 1, 4, 2)[0], both("ear", 4, -5, -5, 1, 4, 2)[1]);
		var gullet = head.bone("gullet", at(0, 0, -4), Box.of("gullet", -2, 0, -1.5F, 4, 9, 2), both("slack", 2, 0, -2.5F, 1, 9, 3)[0], both("slack", 2, 0, -2.5F, 1, 9, 3)[1]);
		gullet.bone("teeth", at(0, 0, 0), Box.of("teeth", -3, 0, -4.4F, 6, 1, 1));
		var jaw = head.bone("jaw", at(0, 0, -4), Box.of("jaw", -4.5F, 0, -4.5F, 9, 4, 7), Box.of("chin", -2, 2, -5.3F, 4, 2, 1));
		jaw.bone("teeth", at(0, 0, 0), Box.of("teeth", -3, -1, -4, 6, 1, 1));
		var leftArm = arm(chest, 1);
		var rightArm = arm(chest, -1);
		var leftLeg = leg(hips, 1);
		var rightLeg = leg(hips, -1);
		WightBody.dress(chest, hips, chestBox, hipsBox, Box.of("yoke", -8, -11, -2, 16, 4, 4), leftArm, rightArm, leftLeg, rightLeg, 8);
		WightBody.hair(head, skull, 5);
		return cut;
	}

	private static WightBody.Limb arm(Bone chest, int side) {
		var upperBox = Box.of("upper_arm", -1.5F, -1.5F, -1.5F, 3, 18, 3);
		var lowerBox = Box.of("lower_arm", -1, -1, -1, 2, 18, 2);
		var upper = chest.bone(side > 0 ? "left_arm" : "right_arm", at(side * 9.5F, -9, 0, -0.35F, 0, side * -0.22F), upperBox);
		var lower = upper.bone("lower", at(0, 16.5F, 0, -0.35F, 0, side * 0.25F), lowerBox, Box.of("elbow", -1.5F, -1, -1.5F, 3, 2, 3).grown(0.2F));
		var hand = lower.bone("end", at(0, 16.5F, 0, 0.3F, 0, 0), Box.of("palm", -2, 0, -1, 4, 4, 2));
		// Two bones to a finger: it stands on the joint between them.
		for (int i = 0; i < 4; i++) {
			var finger = hand.bone("finger" + i, at(-1.5F + i, 3.5F, 0, -0.25F, 0, 0.16F * (1.5F - i)), Box.of("finger", -0.5F, 0, -0.5F, 1, 5, 1));
			finger.bone("tip", at(0, 4.5F, 0, 1.75F, 0, 0), Box.of("finger_tip", -0.5F, 0, -0.5F, 1, 5, 1));
		}
		return new WightBody.Limb(upper, lower, hand, upperBox, lowerBox);
	}

	private static WightBody.Limb leg(Bone hips, int side) {
		var upperBox = Box.of("thigh", -1.5F, 0, -1.5F, 3, 12, 3);
		var lowerBox = Box.of("shank", -1, 0, -1, 2, 15, 2);
		var thigh = hips.bone(side > 0 ? "left_leg" : "right_leg", at(side * 2.5F, 1, 0, -1.05F, side * -0.25F, 0), upperBox);
		var shank = thigh.bone("lower", at(0, 11, 0, 1.5F, 0, 0), lowerBox, Box.of("knee", -1.5F, -1, -1.5F, 3, 2, 3).grown(0.2F));
		var foot = shank.bone("end", at(0, 14, 0, -0.55F, 0, 0), Box.of("foot", -1.5F, 0, -4, 3, 1, 5));
		return new WightBody.Limb(thigh, shank, foot, upperBox, lowerBox);
	}

	@Override
	void pose(WightRenderState state) {
		fold(state.bend);
		settle(state.ageInTicks);
		head.yRot += state.yRot * TO_RADIANS * 0.6F;
		neck.yRot += state.yRot * TO_RADIANS * 0.3F;
		head.xRot += state.xRot * TO_RADIANS * 0.6F;
		haul(state.walkAnimationPos * 0.5F, Math.min(state.walkAnimationSpeed * 1.4F, 1));
		float blow = blow(state.strike) * state.agape;
		slam(blow);
		knock(state.strike, 1 - state.agape);
		gape(state.agape, blow, state.ageInTicks);
	}

	/** Down at the hips and flat in the back, with the elbows up behind it: what it takes to get under a lintel. */
	private void fold(float bend) {
		hips.xRot += 0.35F * bend;
		waist.xRot += 0.4F * bend;
		neck.xRot -= 0.7F * bend;
		head.xRot -= 0.1F * bend;
		float pitch = hips.xRot + waist.xRot + chest.xRot + neck.xRot;
		head.y += HANGS * bend * Mth.cos(pitch);
		head.z -= HANGS * bend * Mth.sin(pitch);
		leftLeg.turn(-0.8F * bend, 0, 0.5F * bend, 0, 0);
		rightLeg.turn(-0.8F * bend, 0, 0.5F * bend, 0, 0);
		leftArm.turn(0.35F * bend, 0, -1.75F * bend, 0, 0.3F * bend);
		rightArm.turn(0.45F * bend, 0, -1.85F * bend, 0, 0.3F * bend);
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
		leftArm.turn(-0.4F * pull * reach - 0.15F * lift, -0.1F * lift, -0.35F * lift, 0, 0);
		rightArm.turn(-0.4F * Mth.sin(stride - 0.5F) * reach - 0.15F * lift, -0.1F * lift, -0.35F * lift, 0, 0);
		leftLeg.turn(0.35F * pull * reach, 0, 0.25F * (1 - pull) * reach, 0, 0);
		rightLeg.turn(0.35F * Mth.sin(stride + 0.7F) * reach, 0, 0.25F * (1 - pull) * reach, 0, 0);
		chest.xRot += 0.12F * pull * reach;
		head.xRot -= 0.12F * pull * reach;
		head.zRot += 0.1F * Mth.sin(stride * 0.5F) * reach;
	}

	/** Slowly down, and then never quite at rest on the skin that holds it. */
	private void gape(float agape, float blow, float age) {
		float open = agape * (1 + 0.04F * Mth.sin(age * 0.09F)) + 0.15F * blow;
		jaw.y += JAW_DROPS * open;
		jaw.xRot += 0.06F * agape;
		jaw.zRot += 0.05F * agape * Mth.sin(age * 0.05F);
		gullet.yScale = Math.max(SHUT, open);
		gullet.visible = agape > SHUT;
		lowerTeeth.visible = agape > SHUT;
	}

	/** Both arms unfold from behind it and come together in front like a pair of shutters. */
	private void slam(float blow) {
		waist.xRot += 0.2F * blow;
		neck.xRot -= 0.35F * blow;
		leftArm.turn(-2.6F * blow, -0.1F * blow, 1.5F * blow, -0.45F * blow, -0.7F * blow);
		rightArm.turn(-2.4F * blow, -0.1F * blow, 1.4F * blow, -0.45F * blow, -0.7F * blow);
	}

	/** One fist, held up beside its face, falls once. */
	private void knock(float strike, float outside) {
		if (strike <= 0) {
			return;
		}
		float raised = outside * Mth.sin(strike * (float) Math.PI);
		float rap = outside * Math.max(0, Mth.sin(strike * (float) Math.PI * 2 - 1));
		rightArm.turn(-1.15F * raised, 0, -0.9F * raised - 0.5F * rap, 0.3F * raised, 0.4F * rap);
	}
}
