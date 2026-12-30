package com.vailor.dread.client;

import static com.vailor.dread.client.Cut.at;
import static com.vailor.dread.client.WightBody.both;

import com.vailor.dread.DreadMod;
import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.client.Cut.Box;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Sits on its heels with its knees up and its neck too long; behind the small face the skull goes on and on. To move it gets up and lopes. */
final class SquattingWightModel extends WightModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("squatting_wight"), "main");
	static final Cut CUT = cut();
	/** From this pace on it is up. */
	private static final float UP_AT = 0.25F;

	private final ModelPart hips;
	private final ModelPart chest;
	private final ModelPart neck;
	private final ModelPart upperNeck;
	private final ModelPart head;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	SquattingWightModel(ModelPart root, Slot slot) {
		super(root, CUT, slot, "hips", List.of(List.of("hips", "left_leg", "lower", "end"), List.of("hips", "right_leg", "lower", "end"),
				List.of("hips", "chest", "left_arm", "lower", "end"), List.of("hips", "chest", "right_arm", "lower", "end")));
		hips = root.getChild("hips");
		chest = hips.getChild("chest");
		neck = chest.getChild("neck");
		upperNeck = neck.getChild("upper");
		head = upperNeck.getChild("head");
		leftArm = Limb.of(chest, "left_arm", 1);
		rightArm = Limb.of(chest, "right_arm", -1);
		leftLeg = Limb.of(hips, "left_leg", 1);
		rightLeg = Limb.of(hips, "right_leg", -1);
	}

	private static Cut cut() {
		var cut = new Cut();
		var hipsBox = Box.of("hips", -3.5F, -3, -2, 7, 4, 4);
		var chestBox = Box.of("chest", -3.5F, -9, -2, 7, 9, 4);
		var hips = cut.root().bone("hips", at(0, 16, 2), hipsBox);
		var chest = hips.bone("chest", at(0, -2, 0), chestBox);
		var neck = chest.bone("neck", at(0, -8.5F, 0), Box.of("neck", -1, -5, -1, 2, 6, 2));
		var upper = neck.bone("upper", at(0, -4.5F, 0), Box.of("neck", -1, -5, -1, 2, 6, 2));
		var skull = Box.of("skull", -4, -11, -1, 8, 8, 6);
		var head = upper.bone("head", at(0, -4, 1), Box.of("face", -3.5F, -10, -6, 7, 11, 5), Box.of("nose", -1, -7, -7.5F, 2, 4, 2),
				both("brow", 0.8F, -8, -7, 3, 1, 1)[0], both("brow", 0.8F, -8, -7, 3, 1, 1)[1],
				both("cheekbone", 1.8F, -4.6F, -6.6F, 2, 2, 2)[0], both("cheekbone", 1.8F, -4.6F, -6.6F, 2, 2, 2)[1], skull,
				both("ear", 4, -6, 0, 1, 4, 2)[0], both("ear", 4, -6, 0, 1, 4, 2)[1],
				Box.of("nape", -3, -10.4F, 5, 6, 6, 5), Box.of("tail", -2, -9.4F, 10, 4, 4, 4));
		var leftArm = WightBody.arm(chest, 1, 4.4F, -8, 0, 2, 9, 9);
		var rightArm = WightBody.arm(chest, -1, 4.4F, -8, 0, 2, 9, 9);
		var leftLeg = WightBody.leg(hips, 1, 3, 0, 0, 3, 12, 13);
		var rightLeg = WightBody.leg(hips, -1, 3, 0, 0, 3, 12, 13);
		WightBody.dress(chest, hips, chestBox, hipsBox, Box.of("yoke", -5.5F, -9, -2, 11, 4, 4), leftArm, rightArm, leftLeg, rightLeg, 3);
		WightBody.hair(head, skull, 5);
		return cut;
	}

	@Override
	void pose(WightRenderState state) {
		float up = Math.max(state.hunt, Mth.smoothstep(Math.min(1, state.walkAnimationSpeed / UP_AT)));
		float down = 1 - up;
		// On its heels, or half upright with its back still bent.
		leftLeg.turn(-2.05F * down - 0.75F * up, 0.55F * -down - 0.02F * up, 2.15F * down + 1.15F * up, 0.75F * down * -1, -0.1F * down - 0.4F * up);
		rightLeg.turn(-2.05F * down - 0.75F * up, 0.55F * -down - 0.02F * up, 2.15F * down + 1.15F * up, 0.75F * down * -1, -0.1F * down - 0.4F * up);
		chest.xRot += 0.3F * down + 0.75F * up;
		neck.xRot += 0.05F * down - 0.1F * up;
		neck.zRot += 0.1F;
		upperNeck.xRot -= 0.3F * down + 0.35F * up;
		upperNeck.zRot -= 0.2F;
		head.xRot += 0.25F * down - 0.1F * up + state.xRot * TO_RADIANS * 0.7F;
		head.yRot += state.yRot * TO_RADIANS * 0.8F;
		head.zRot += 0.06F + 0.03F * Mth.sin(state.ageInTicks * 0.045F);
		leftArm.turn(-1.15F * down - 1.1F * up, 0.1F, -0.45F * down - 0.1F * up, -0.1F, 0.5F * down + 0.2F * up);
		rightArm.turn(-1.15F * down - 1.1F * up, 0.1F, -0.45F * down - 0.1F * up, -0.1F, 0.5F * down + 0.2F * up);
		lean(state.lean);
		lope(state.walkAnimationPos * 0.55F, up * Math.min(state.walkAnimationSpeed * 1.4F, 1));
		strike(blow(state.strike));
	}

	/** Only the neck goes round the trunk. */
	private void lean(float lean) {
		neck.zRot -= 0.5F * lean;
		upperNeck.zRot -= 0.35F * lean;
		head.zRot += 0.35F * lean;
	}

	/** Both legs almost together, the head level through it all. */
	private void lope(float at, float pace) {
		float left = Mth.sin(at);
		float right = Mth.sin(at - 1.1F);
		leftLeg.turn(-0.6F * left * pace, 0, 0.45F * pace * (1 + Mth.cos(at)), 0, 0);
		rightLeg.turn(-0.6F * right * pace, 0, 0.45F * pace * (1 + Mth.cos(at - 1.1F)), 0, 0);
		leftArm.turn(0.5F * right * pace, 0, -0.2F * pace, 0, 0);
		rightArm.turn(0.5F * left * pace, 0, -0.2F * pace, 0, 0);
		chest.xRot += 0.12F * pace * left;
		neck.xRot -= 0.12F * pace * left;
	}

	private void strike(float blow) {
		chest.xRot += 0.2F * blow;
		neck.xRot += 0.5F * blow;
		upperNeck.xRot -= 0.3F * blow;
		leftArm.turn(-0.9F * blow, 0.35F * blow, -0.4F * blow, -0.4F * blow, 0);
		rightArm.turn(-1.1F * blow, 0.35F * blow, -0.4F * blow, -0.4F * blow, 0);
	}
}
