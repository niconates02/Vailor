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

/** Straight and thin as a young trunk, its arms down to its shins. Its face is twice as long as it should be, the jaw fallen in. */
final class TallWightModel extends WightModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("tall_wight"), "main");
	static final Cut CUT = cut();

	private final ModelPart hips;
	private final ModelPart waist;
	private final ModelPart chest;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	TallWightModel(ModelPart root, Slot slot) {
		super(root, CUT, slot, "hips", List.of(List.of("hips", "left_leg", "lower", "end"), List.of("hips", "right_leg", "lower", "end")));
		hips = root.getChild("hips");
		waist = hips.getChild("waist");
		chest = waist.getChild("chest");
		neck = chest.getChild("neck");
		head = neck.getChild("head");
		jaw = head.getChild("jaw");
		leftArm = Limb.of(chest, "left_arm", 1);
		rightArm = Limb.of(chest, "right_arm", -1);
		leftLeg = Limb.of(hips, "left_leg", 1);
		rightLeg = Limb.of(hips, "right_leg", -1);
	}

	private static Cut cut() {
		var cut = new Cut();
		var hipsBox = Box.of("hips", -2.5F, -4, -1.5F, 5, 4, 3);
		var chestBox = Box.of("chest", -3, -9, -1.5F, 6, 9, 3);
		var hips = cut.root().bone("hips", at(0, 8, 0), hipsBox);
		var waist = hips.bone("waist", at(0, -3.5F, 0), Box.of("waist", -1.5F, -6, -1, 3, 7, 2));
		var chest = waist.bone("chest", at(0, -5, 0), chestBox);
		var neck = chest.bone("neck", at(0, -9, 0), Box.of("neck", -1, -3, -1, 2, 4, 2));
		var skull = Box.of("skull", -3.5F, -19, -6, 7, 9, 7);
		var head = neck.bone("head", at(0, 1.5F, -1.5F), skull, Box.of("nose", -0.5F, -14.5F, -7.4F, 1, 4, 2), Box.of("cheeks", -2.5F, -10, -4.6F, 5, 4, 5),
				both("brow", 1, -16, -7, 3, 1, 2)[0], both("brow", 1, -16, -7, 3, 1, 2)[1],
				both("cheekbone", 2, -12, -6.8F, 2, 2, 3)[0], both("cheekbone", 2, -12, -6.8F, 2, 2, 3)[1],
				both("ear", 3.5F, -15, -3, 1, 5, 2)[0], both("ear", 3.5F, -15, -3, 1, 5, 2)[1]);
		head.bone("jaw", at(0, -6.4F, -1), Box.of("jaw", -2, 0, -4.4F, 4, 6, 4), Box.of("chin", -1.5F, 4, -5, 3, 2, 1));
		var leftArm = WightBody.arm(chest, 1, 4, -8, 0, 2, 11, 10);
		var rightArm = WightBody.arm(chest, -1, 4, -8, 0, 2, 11, 10);
		var leftLeg = WightBody.leg(hips, 1, 1.4F, -1, 0, 2, 9, 9);
		var rightLeg = WightBody.leg(hips, -1, 1.4F, -1, 0, 2, 9, 9);
		WightBody.dress(chest, hips, chestBox, hipsBox, Box.of("yoke", -5, -9, -1.5F, 10, 4, 3), leftArm, rightArm, leftLeg, rightLeg, 8);
		WightBody.hair(head, skull, 4);
		return cut;
	}

	@Override
	void pose(WightRenderState state) {
		float hunt = state.hunt;
		waist.xRot += 0.04F + 0.3F * hunt;
		neck.xRot += 0.1F;
		head.xRot += state.xRot * TO_RADIANS * 0.7F - 0.12F * hunt;
		head.yRot += state.yRot * TO_RADIANS;
		// Never quite straight on its neck, and hardly alive while it stands.
		head.zRot += 0.05F + 0.02F * Mth.sin(state.ageInTicks * 0.04F);
		leftArm.turn(0, 0.13F, -0.06F, -0.1F, 0);
		rightArm.turn(0, 0.13F, -0.06F, -0.1F, 0);
		lean(state.lean);
		stride(state.walkAnimationPos * 0.6F, Math.min(state.walkAnimationSpeed * 1.3F, 1), hunt);
		reach(hunt, state.ageInTicks);
		strike(blow(state.strike));
	}

	/** The body bends out from behind the trunk; the far hand stays on the bark. */
	private void lean(float lean) {
		float far = Math.abs(lean);
		waist.zRot -= 0.2F * lean;
		chest.zRot -= 0.14F * lean;
		head.zRot -= 0.3F * lean;
		(lean > 0 ? leftArm : rightArm).turn(-1.25F * far, 0.1F * far, -0.5F * far, -0.2F * far, 0.4F * far);
	}

	private void stride(float at, float pace, float hunt) {
		float wide = (0.45F + 0.35F * hunt) * pace;
		float left = Mth.sin(at);
		leftLeg.turn(-wide * left, 0, 0.7F * wide * (1 + Mth.cos(at)), 0, 0);
		rightLeg.turn(wide * left, 0, 0.7F * wide * (1 - Mth.cos(at)), 0, 0);
		// So little that it looks carried rather than walking.
		leftArm.turn(0.2F * pace * left * (1 - hunt), 0, 0, 0, 0);
		rightArm.turn(-0.2F * pace * left * (1 - hunt), 0, 0, 0, 0);
		chest.zRot += 0.05F * pace * left;
	}

	private void reach(float hunt, float age) {
		float tremble = 0.05F * Mth.sin(age * 0.5F);
		leftArm.turn((-1.35F + tremble) * hunt, 0.12F * hunt, -0.25F * hunt, 0, -0.4F * hunt);
		rightArm.turn((-1.2F - tremble) * hunt, 0.12F * hunt, -0.35F * hunt, 0, -0.4F * hunt);
		jaw.y += 0.4F * hunt;
		jaw.xRot += 0.2F * hunt;
	}

	private void strike(float blow) {
		waist.xRot += 0.35F * blow;
		leftArm.turn(-0.7F * blow, -0.2F * blow, 0.5F * blow, 0, 0.6F * blow);
		rightArm.turn(-0.9F * blow, -0.2F * blow, 0.6F * blow, 0, 0.6F * blow);
	}
}
