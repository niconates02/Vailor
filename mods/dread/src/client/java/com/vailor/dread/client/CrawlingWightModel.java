package com.vailor.dread.client;

import static com.vailor.dread.client.Cut.at;
import static com.vailor.dread.client.Cut.with;
import static com.vailor.dread.client.WightBody.both;

import com.vailor.dread.DreadMod;
import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.client.Cut.Bone;
import com.vailor.dread.client.Cut.Box;
import com.vailor.dread.client.Cut.Hang;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** On all fours, elbows and knees above its back. The skull has gone on growing, and the small face under it has not. */
final class CrawlingWightModel extends WightModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("crawling_wight"), "main");
	static final Cut CUT = cut();
	private static final float THIN = -0.35F;

	private final ModelPart trunk;
	private final ModelPart hips;
	private final ModelPart neck;
	private final ModelPart head;
	private final Limb leftArm;
	private final Limb rightArm;
	private final Limb leftLeg;
	private final Limb rightLeg;

	CrawlingWightModel(ModelPart root, Slot slot) {
		super(root, CUT, slot, "trunk", List.of(List.of("trunk", "left_arm", "lower", "end"), List.of("trunk", "right_arm", "lower", "end"),
				List.of("trunk", "hips", "left_leg", "lower", "end"), List.of("trunk", "hips", "right_leg", "lower", "end")));
		trunk = root.getChild("trunk");
		hips = trunk.getChild("hips");
		neck = trunk.getChild("neck");
		head = neck.getChild("head");
		leftArm = Limb.of(trunk, "left_arm", 1);
		rightArm = Limb.of(trunk, "right_arm", -1);
		leftLeg = Limb.of(hips, "left_leg", 1);
		rightLeg = Limb.of(hips, "right_leg", -1);
	}

	private static Cut cut() {
		var cut = new Cut();
		var trunk = cut.root().bone("trunk", at(0, 12, 0), Box.of("chest", -4, -3, -8, 8, 5, 11), Box.of("spine", -0.5F, -3.7F, -7, 1, 1, 10));
		var hips = trunk.bone("hips", at(0, 0, 2.5F), Box.of("hips", -3, -2, 0, 6, 4, 8), Box.of("spine", -0.5F, -2.6F, -1.5F, 1, 1, 10));
		var neck = trunk.bone("neck", at(0, -1, -7), Box.of("neck", -1, -5, -1, 2, 6, 2));
		var skull = Box.of("skull", -6, -15, -6, 12, 8, 11);
		var head = neck.bone("head", at(0, -4, 0), skull, Box.of("crown", -4, -17, -4, 8, 2, 8), Box.of("swelling", -8, -13, -4, 2, 5, 7),
				Box.of("lump", 6, -12, -2, 1, 4, 5), Box.of("face", -3.5F, -7.4F, -5.2F, 7, 7, 5), Box.of("nose", -0.5F, -5.8F, -6.2F, 1, 3, 1),
				both("brow", 0.8F, -7.6F, -6.4F, 3, 1, 2)[0], both("brow", 0.8F, -7.6F, -6.4F, 3, 1, 2)[1],
				both("ear", 3.5F, -6, -3, 1, 3, 2)[0], both("ear", 3.5F, -6, -3, 1, 3, 2)[1], Box.of("chin", -1.5F, -1, -5.8F, 3, 1, 2));
		var leftArm = WightBody.arm(trunk, 1, 4, -1, -6, 2, 12, 13);
		var rightArm = WightBody.arm(trunk, -1, 4, -1, -6, 2, 12, 13);
		var leftLeg = WightBody.leg(hips, 1, 3, 0, 7, 2, 12, 18);
		var rightLeg = WightBody.leg(hips, -1, 3, 0, 7, 2, 12, 18);
		dress(trunk, hips, leftArm, rightArm, leftLeg, rightLeg);
		WightBody.hair(head, skull, 6);
		return cut;
	}

	private static Box across(String name, int width, int height) {
		return new Box(name, -width / 2F, 0, -0.5F, width, height, 1, 0, 0, THIN);
	}

	private static Box along(String name, int length, int height) {
		return new Box(name, -0.5F, 0, -length / 2F, 1, height, length, THIN, 0, 0);
	}

	/** Cloth over a back that lies flat: it hangs from the flanks and the belly, not from the shoulders. */
	private static void dress(Bone trunk, Bone hips, WightBody.Limb leftArm, WightBody.Limb rightArm, WightBody.Limb leftLeg, WightBody.Limb rightLeg) {
		int[] shawl = with(Attire.SHAWL);
		trunk.wear(Slot.SHOULDERS, shawl, Hang.CLOSE, at(0, 0, 0), new Box("shawl", -4, -4, -8, 8, 4, 7, 0.8F, 0.75F, 0.5F));
		trunk.wear(Slot.SHOULDERS, shawl, Hang.SIDE, at(4.8F, -0.5F, -3), along("shawl_side", 7, 7));
		trunk.wear(Slot.SHOULDERS, shawl, Hang.SIDE, at(-4.8F, -0.5F, -3), along("shawl_side", 7, 7));
		sleeve(leftArm, Attire.LEFT_SLEEVE);
		sleeve(rightArm, Attire.RIGHT_SLEEVE);
		int[] hood = with(Attire.HOOD);
		trunk.wear(Slot.SHOULDERS, hood, Hang.CLOSE, at(0, -3, -6, 0.2F, 0, 0), Box.of("hood", -3, -3, 0, 6, 3, 5));
		trunk.wear(Slot.SHOULDERS, hood, Hang.CLOSE, at(0, 0, 0), new Box("cowl", -4, -3, -8, 8, 5, 3, 0.7F, 0.7F, 0.6F));
		trunk.wear(Slot.SHOULDERS, hood, Hang.FREE, at(0, 2, -7), across("cowl_front", 5, 6));

		int[] shirt = with(Attire.SHIRT);
		trunk.wear(Slot.BODY, shirt, Hang.CLOSE, at(0, 0, 0), new Box("shirt", -4, -3, -8, 8, 5, 11, 0.4F, 0.4F, 0.2F));
		trunk.wear(Slot.BODY, shirt, Hang.FREE, at(0, 2, -4), across("belly_cloth", 8, 5));
		trunk.wear(Slot.BODY, shirt, Hang.FREE, at(1, 2, 2), across("belly_rag", 6, 7));
		int[] sack = with(Attire.SACK);
		trunk.wear(Slot.BODY, sack, Hang.CLOSE, at(0, 0, 0), new Box("sack", -4, -3, -7, 8, 5, 10, 0.6F, 0.6F, 0.6F));
		trunk.wear(Slot.BODY, sack, Hang.CLOSE, at(0, 0, 0), new Box("string", -4, -3, 1, 8, 5, 1, 0.8F, 0.8F, 0));
		trunk.wear(Slot.BODY, sack, Hang.SIDE, at(4.6F, 1, -2), along("sack_side", 10, 7));
		trunk.wear(Slot.BODY, sack, Hang.SIDE, at(-4.6F, 1, -2), along("sack_side", 10, 7));
		int[] strips = with(Attire.STRIPS);
		trunk.wear(Slot.BODY, strips, Hang.CLOSE, at(0, 0, 0), new Box("strip", -4, -3, -6, 8, 5, 3, 0.45F, 0.45F, 0));
		trunk.wear(Slot.BODY, strips, Hang.CLOSE, at(0, 0, 0), new Box("strip_low", -4, -3, -1, 8, 5, 2, 0.45F, 0.45F, 0));
		trunk.wear(Slot.BODY, strips, Hang.FREE, at(-2, 2, -5), across("strip_end", 2, 7));
		trunk.wear(Slot.BODY, strips, Hang.FREE, at(2, 2, 0), across("strip_tail", 3, 8));

		hips.wear(Slot.HIPS, with(Attire.LOINCLOTH, Attire.SKIRT, Attire.LEFT_TROUSER, Attire.RIGHT_TROUSER), Hang.CLOSE, at(0, 0, 0),
				new Box("belt", -3, -2, 3, 6, 4, 2, 0.4F, 0.4F, 0));
		int[] cloth = with(Attire.LOINCLOTH);
		hips.wear(Slot.HIPS, cloth, Hang.FREE, at(0, 1.5F, 4), across("loin_front", 4, 6));
		hips.wear(Slot.HIPS, cloth, Hang.BACK, at(0, -2, 8.4F), across("loin_back", 5, 10));
		int[] skirt = with(Attire.SKIRT);
		hips.wear(Slot.HIPS, skirt, Hang.CLOSE, at(0, 0, 0), new Box("skirt", -3, -2, 3, 6, 4, 5, 0.6F, 0.6F, 0.5F));
		hips.wear(Slot.HIPS, skirt, Hang.BACK, at(0, 0, 8.6F), across("skirt_back", 7, 9));
		hips.wear(Slot.HIPS, skirt, Hang.SIDE, at(3.6F, 1, 5.5F), along("skirt_side", 5, 7));
		hips.wear(Slot.HIPS, skirt, Hang.SIDE, at(-3.6F, 1, 5.5F), along("skirt_side", 5, 7));
		hips.wear(Slot.HIPS, with(Attire.LEFT_TROUSER, Attire.RIGHT_TROUSER), Hang.CLOSE, at(0, 0, 0), new Box("seat", -3, -2, 4, 6, 4, 4, 0.3F, 0.3F, 0.3F));
		WightBody.trouser(leftLeg, Attire.LEFT_TROUSER);
		WightBody.trouser(rightLeg, Attire.RIGHT_TROUSER);
		WightBody.wraps(leftArm, rightArm, leftLeg, rightLeg);
	}

	/** The rag falls from the arm, which goes sideways here. */
	private static void sleeve(WightBody.Limb arm, int choice) {
		arm.upper().wear(Slot.SHOULDERS, with(choice), Hang.CLOSE, at(0, 0, 0), arm.upperBox().slice("sleeve", -1, 9).grown(0.45F));
		arm.lower().wear(Slot.SHOULDERS, with(choice), Hang.CLOSE, at(0, 0, 0), arm.lowerBox().slice("sleeve_end", -1, 7).grown(0.4F));
	}

	@Override
	void pose(WightRenderState state) {
		float hunt = state.hunt;
		float pace = Math.min(state.walkAnimationSpeed * 1.4F, 1);
		leftArm.turn(-0.5F, 2, 0.15F, -1.9F, -0.9F);
		rightArm.turn(-0.5F, 2, 0.15F, -1.9F, -0.9F);
		leftLeg.turn(0.45F, 2.1F, -0.1F, -2, 0);
		rightLeg.turn(0.45F, 2.1F, -0.1F, -2, 0);
		// The face stays upright whatever the back does, and never quite level.
		neck.xRot += 2.35F - 0.45F * hunt;
		head.xRot += -2.4F + 0.45F * hunt + state.xRot * TO_RADIANS * 0.6F;
		head.yRot += state.yRot * TO_RADIANS * 0.8F;
		head.zRot += 0.1F + 0.03F * Mth.sin(state.ageInTicks * 0.05F);
		trunk.xRot -= 0.08F * hunt;
		lean(state.lean);
		float at = state.walkAnimationPos * 0.75F;
		step(leftArm, at, pace);
		step(rightLeg, at + 0.5F, pace);
		step(rightArm, at + (float) Math.PI, pace);
		step(leftLeg, at + (float) Math.PI + 0.5F, pace);
		trunk.zRot += 0.07F * pace * Mth.sin(at);
		hips.yRot += 0.12F * pace * Mth.sin(at);
		strike(blow(state.strike));
	}

	/** Head first past the trunk, one shoulder low. */
	private void lean(float lean) {
		trunk.zRot -= 0.16F * lean;
		neck.zRot -= 0.35F * lean;
		head.zRot -= 0.35F * lean;
	}

	private static void step(Limb limb, float at, float pace) {
		float forward = Mth.sin(at) * pace;
		float lift = Math.max(0, Mth.cos(at)) * pace;
		limb.turn(-0.4F * forward, 0.22F * lift, 0.4F * forward, 0.1F * lift, 0);
	}

	/** Up on its hind legs for a moment, both hands down on whoever is there. */
	private void strike(float blow) {
		trunk.xRot -= 0.5F * blow;
		head.xRot += 0.5F * blow;
		leftArm.turn(-1.1F * blow, -0.5F * blow, -0.2F * blow, 0.7F * blow, 0.6F * blow);
		rightArm.turn(-1.1F * blow, -0.5F * blow, -0.2F * blow, 0.7F * blow, 0.6F * blow);
	}
}
