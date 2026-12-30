package com.vailor.dread.client;

import static com.vailor.dread.client.Cut.at;
import static com.vailor.dread.client.Cut.with;

import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.client.Cut.Bone;
import com.vailor.dread.client.Cut.Box;
import com.vailor.dread.client.Cut.Hang;

/** What the wights and the Latchwight have in common: limbs of two long bones, and the rags for a body that is upright. */
final class WightBody {
	/** Thinner than a pixel: cloth. */
	private static final float THIN = -0.35F;

	private WightBody() {
	}

	/** A limb whose upper bone hangs from a joint at 0, 0, 0. */
	record Limb(Bone upper, Bone lower, Bone end, Box upperBox, Box lowerBox) {
	}

	static Box length(String name, int thick, int length) {
		return Box.of(name, -thick / 2F, 0, -thick / 2F, thick, length, thick);
	}

	/** @param side 1 for the left, which is positive x */
	static Limb arm(Bone body, int side, float x, float y, float z, int thick, int upper, int lower) {
		Box upperBox = length("upper_arm", thick, upper);
		Box lowerBox = length("lower_arm", 2, lower);
		Bone shoulder = body.bone(side > 0 ? "left_arm" : "right_arm", at(side * x, y, z), upperBox);
		Bone elbow = shoulder.bone("lower", at(0, upper - 0.5F, 0), lowerBox.grown(-0.1F), Box.of("elbow", -1.5F, -1, -1.5F, 3, 2, 3).grown((thick - 3) / 2F + 0.2F));
		Bone hand = elbow.bone("end", at(0, lower - 0.3F, 0), Box.of("palm", -1.5F, 0, -1, 3, 3, 2), Box.of("knuckles", -1.5F, 2, -1.4F, 3, 1, 1).grown(0.1F));
		for (int i = 0; i < 3; i++) {
			hand.bone("finger" + i, at(-1.2F + 1.2F * i, 2.6F, 0, -0.2F, 0, 0.16F * (1 - i)), Box.of("finger", -0.5F, 0, -0.5F, 1, 5, 1));
		}
		return new Limb(shoulder, elbow, hand, upperBox, lowerBox);
	}

	static Limb leg(Bone hips, int side, float x, float y, float z, int thick, int thigh, int shank) {
		Box upperBox = length("thigh", thick, thigh);
		Box lowerBox = length("shank", 2, shank);
		Bone hip = hips.bone(side > 0 ? "left_leg" : "right_leg", at(side * x, y, z), upperBox);
		Bone knee = hip.bone("lower", at(0, thigh - 0.5F, 0), lowerBox.grown(-0.1F), Box.of("knee", -1.5F, -1, -1.5F, 3, 2, 3).grown((thick - 3) / 2F + 0.2F));
		Bone foot = knee.bone("end", at(0, shank - 0.8F, 0), Box.of("foot", -1.5F, 0, -4, 3, 1, 5));
		return new Limb(hip, knee, foot, upperBox, lowerBox);
	}

	static Box[] both(String name, float inner, float y, float z, int width, int height, int depth) {
		return new Box[] {Box.of(name, -inner - width, y, z, width, height, depth), Box.of(name, inner, y, z, width, height, depth)};
	}

	/** A flat piece before or behind something, sewn on at its upper edge. */
	private static Box sheet(String name, int width, int height) {
		return new Box(name, -width / 2F, 0, -0.5F, width, height, 1, 0, 0, THIN);
	}

	private static Box sideSheet(String name, int depth, int height) {
		return new Box(name, -0.5F, 0, -depth / 2F, 1, height, depth, THIN, 0, 0);
	}

	/**
	 * @param yoke across the shoulders, where a shawl lies
	 * @param drop from the lower edge of the chest to where the legs begin
	 */
	static void dress(Bone chest, Bone hips, Box chestBox, Box hipsBox, Box yoke, Limb leftArm, Limb rightArm, Limb leftLeg, Limb rightLeg, int drop) {
		shoulders(chest, chestBox, yoke, leftArm, rightArm);
		body(chest, chestBox, drop);
		hips(hips, hipsBox, leftLeg, rightLeg);
		wraps(leftArm, rightArm, leftLeg, rightLeg);
	}

	private static void shoulders(Bone chest, Box chestBox, Box yoke, Limb leftArm, Limb rightArm) {
		float front = yoke.z() - 0.8F;
		float back = yoke.z() + yoke.depth() + 0.8F;
		float edge = yoke.y() + yoke.height() - 0.5F;
		int[] shawl = with(Attire.SHAWL);
		chest.wear(Slot.SHOULDERS, shawl, Hang.CLOSE, at(0, 0, 0), yoke.named("shawl").grown(0.8F).raised(0.3F));
		chest.wear(Slot.SHOULDERS, shawl, Hang.FRONT, at(chestBox.width() / 4F, edge, front), sheet("shawl_front", chestBox.width() / 2 + 2, 7));
		chest.wear(Slot.SHOULDERS, shawl, Hang.BACK, at(-0.5F, edge, back), sheet("shawl_back", yoke.width() - 2, 9));
		sleeve(leftArm, Attire.LEFT_SLEEVE);
		sleeve(rightArm, Attire.RIGHT_SLEEVE);
		int[] hood = with(Attire.HOOD);
		chest.wear(Slot.SHOULDERS, hood, Hang.CLOSE, at(0, chestBox.y(), chestBox.z() + chestBox.depth(), -0.25F, 0, 0), Box.of("hood", -3, -2, -1, 6, 5, 3));
		chest.wear(Slot.SHOULDERS, hood, Hang.CLOSE, at(0, 0, 0), chestBox.slice("cowl", 0, 3).grown(0.75F).raised(0.2F));
		chest.wear(Slot.SHOULDERS, hood, Hang.FRONT, at(0, chestBox.y() + 2.5F, chestBox.z() - 0.8F), sheet("cowl_front", 4, 5));
	}

	private static void sleeve(Limb arm, int choice) {
		Box over = arm.upperBox;
		arm.upper.wear(Slot.SHOULDERS, with(choice), Hang.CLOSE, at(0, 0, 0), over.slice("sleeve", -1, 9).grown(0.45F));
		arm.upper.wear(Slot.SHOULDERS, with(choice), Hang.FREE, at(0, 7, over.depth() / 2F + 0.2F), sheet("sleeve_end", over.width(), 6));
	}

	private static void body(Bone chest, Box box, int drop) {
		float front = box.z() - 0.6F;
		float back = box.z() + box.depth() + 0.6F;
		float side = box.width() / 2F + 0.6F;
		float edge = box.y() + box.height();
		int[] shirt = with(Attire.SHIRT);
		chest.wear(Slot.BODY, shirt, Hang.CLOSE, at(0, 0, 0), box.named("shirt").grown(0.4F));
		chest.wear(Slot.BODY, shirt, Hang.FRONT, at(1, edge - 0.5F, front + 0.2F), sheet("shirt_front", box.width() - 2, 5));
		chest.wear(Slot.BODY, shirt, Hang.BACK, at(0, edge - 0.5F, back - 0.2F), sheet("shirt_back", box.width(), 6));
		int[] sack = with(Attire.SACK);
		chest.wear(Slot.BODY, sack, Hang.CLOSE, at(0, 0, 0), box.named("sack").grown(0.6F));
		chest.wear(Slot.BODY, sack, Hang.CLOSE, at(0, 0, 0), box.slice("string", box.height() - 2, 1).grown(0.8F));
		chest.wear(Slot.BODY, sack, Hang.FRONT, at(0, edge - 1, front), sheet("sack_front", box.width(), drop + 4));
		chest.wear(Slot.BODY, sack, Hang.BACK, at(0, edge - 1, back), sheet("sack_back", box.width(), drop + 4));
		chest.wear(Slot.BODY, sack, Hang.SIDE, at(side, edge - 1, box.z() + box.depth() / 2F), sideSheet("sack_side", box.depth(), drop + 3));
		chest.wear(Slot.BODY, sack, Hang.SIDE, at(-side, edge - 1, box.z() + box.depth() / 2F), sideSheet("sack_side", box.depth(), drop + 3));
		int[] strips = with(Attire.STRIPS);
		chest.wear(Slot.BODY, strips, Hang.CLOSE, at(0, 0, 0), box.slice("strip", 1, 3).grown(0.45F));
		chest.wear(Slot.BODY, strips, Hang.CLOSE, at(0, 0, 0), box.slice("strip_low", box.height() - 4, 2).grown(0.45F));
		chest.wear(Slot.BODY, strips, Hang.FRONT, at(-box.width() / 4F, box.y() + 3.5F, front + 0.2F), sheet("strip_end", 2, 9));
		chest.wear(Slot.BODY, strips, Hang.BACK, at(box.width() / 4F, edge - 2.5F, back - 0.2F), sheet("strip_tail", 3, 11));
	}

	private static void hips(Bone hips, Box box, Limb leftLeg, Limb rightLeg) {
		float top = box.y() + 1;
		float front = box.z() - 0.6F;
		float back = box.z() + box.depth() + 0.6F;
		float side = box.width() / 2F + 0.6F;
		hips.wear(Slot.HIPS, with(Attire.LOINCLOTH, Attire.SKIRT, Attire.LEFT_TROUSER, Attire.RIGHT_TROUSER), Hang.CLOSE, at(0, 0, 0),
				box.slice("belt", 0, 2).grown(0.4F));
		int[] cloth = with(Attire.LOINCLOTH);
		hips.wear(Slot.HIPS, cloth, Hang.FRONT, at(0, top, front), sheet("loin_front", 4, 10));
		hips.wear(Slot.HIPS, cloth, Hang.BACK, at(0, top, back), sheet("loin_back", 5, 8));
		int[] skirt = with(Attire.SKIRT);
		hips.wear(Slot.HIPS, skirt, Hang.FRONT, at(0, top, front), sheet("skirt_front", box.width() + 1, 9));
		hips.wear(Slot.HIPS, skirt, Hang.BACK, at(0, top, back), sheet("skirt_back", box.width() + 1, 11));
		hips.wear(Slot.HIPS, skirt, Hang.SIDE, at(side, top, box.z() + box.depth() / 2F), sideSheet("skirt_side", box.depth() + 1, 8));
		hips.wear(Slot.HIPS, skirt, Hang.SIDE, at(-side, top, box.z() + box.depth() / 2F), sideSheet("skirt_side", box.depth() + 1, 8));
		hips.wear(Slot.HIPS, with(Attire.LEFT_TROUSER, Attire.RIGHT_TROUSER), Hang.CLOSE, at(0, 0, 0), box.named("seat").grown(0.3F));
		trouser(leftLeg, Attire.LEFT_TROUSER);
		trouser(rightLeg, Attire.RIGHT_TROUSER);
	}

	static void trouser(Limb leg, int choice) {
		leg.upper.wear(Slot.HIPS, with(choice), Hang.CLOSE, at(0, 0, 0), leg.upperBox.named("trouser").grown(0.45F));
		leg.lower.wear(Slot.HIPS, with(choice), Hang.CLOSE, at(0, 0, 0), Box.of("trouser_leg", -1.5F, -1, -1.5F, 3, 6, 3).grown((leg.upperBox.width() - 3) / 2F + 0.4F));
		leg.lower.wear(Slot.HIPS, with(choice), Hang.FREE, at(0, 4.5F, 1.5F), sheet("trouser_end", 2, 4));
	}

	static void wraps(Limb leftArm, Limb rightArm, Limb leftLeg, Limb rightLeg) {
		wrap(leftArm, "arm_wrap", with(Attire.FOREARMS, Attire.LEFT_ARM_RIGHT_SHIN));
		wrap(rightArm, "arm_wrap", with(Attire.FOREARMS, Attire.RIGHT_ARM_LEFT_SHIN));
		wrap(leftLeg, "shin_wrap", with(Attire.SHINS, Attire.RIGHT_ARM_LEFT_SHIN));
		wrap(rightLeg, "shin_wrap", with(Attire.SHINS, Attire.LEFT_ARM_RIGHT_SHIN));
	}

	private static void wrap(Limb limb, String name, int[] choices) {
		Box over = limb.lowerBox;
		limb.lower.wear(Slot.WRAPS, choices, Hang.CLOSE, at(0, 0, 0), over.slice(name, 2, over.height() - 3).grown(0.3F));
		limb.lower.wear(Slot.WRAPS, choices, Hang.FREE, at(0, over.height() / 2F, 1.4F), sheet("wrap_end", 1, 5));
	}

	/**
	 * What is left of its hair, on a skull of that size.
	 *
	 * @param around how deep the strands at the sides are
	 */
	static void hair(Bone head, Box skull, int around) {
		head.wear(Slot.HAIR, with(Attire.THIN, Attire.LONG_STRANDS, Attire.BEHIND), Hang.CLOSE, at(0, 0, 0), new Box("hair", skull.x(), skull.y(), skull.z(),
				skull.width(), skull.height(), skull.depth(), 0.15F, 0.15F, 0.15F));
		float middle = skull.x() + skull.width() / 2F;
		float side = skull.width() / 2F + 0.5F;
		float back = skull.z() + skull.depth();
		head.wear(Slot.HAIR, with(Attire.LONG_STRANDS), Hang.SIDE, at(middle + side, skull.y() + 2, back - around / 2F), sideSheet("strands_side", around, 12));
		head.wear(Slot.HAIR, with(Attire.LONG_STRANDS), Hang.SIDE, at(middle - side, skull.y() + 2, back - around / 2F), sideSheet("strands_side", around, 12));
		head.wear(Slot.HAIR, with(Attire.LONG_STRANDS, Attire.BEHIND), Hang.BACK, at(middle, skull.y() + 2, back + 0.4F), sheet("strands_back", skull.width() - 1, 13));
	}
}
