package com.vailor.dread.client;

import net.minecraft.util.Mth;

/**
 * What one wight wears and how its skin and hair look, all told by the one number its server gave it. The same number is the same
 * creature for everybody and for good, so the order of the choices below must stay as it is. Two that come one after the other have
 * numbers that differ in what is left after a division, so shoulders and body, which are seen first, are taken from that.
 *
 * @param length how long the torn ends are, as a share of what they are cut to
 */
record Attire(int shoulders, int body, int hips, int wraps, int hair, float length, int skinTone, int hairTone, int shouldersCloth, int bodyCloth,
		int hipsCloth, int wrapsCloth) {
	/** On its shoulders. {@link #NOTHING} stands for bare in every place. */
	static final int SHAWL = 1;
	static final int LEFT_SLEEVE = 2;
	static final int RIGHT_SLEEVE = 3;
	static final int HOOD = 4;

	static final int SHIRT = 1;
	static final int SACK = 2;
	static final int STRIPS = 3;

	static final int LOINCLOTH = 1;
	static final int SKIRT = 2;
	static final int LEFT_TROUSER = 3;
	static final int RIGHT_TROUSER = 4;

	static final int FOREARMS = 1;
	static final int SHINS = 2;
	static final int LEFT_ARM_RIGHT_SHIN = 3;
	static final int RIGHT_ARM_LEFT_SHIN = 4;

	/** Thin on the skull, and in the later two with strands that hang at the sides or behind. */
	static final int THIN = 1;
	static final int LONG_STRANDS = 2;
	static final int BEHIND = 3;

	static final int NOTHING = 0;

	/** Undyed, moss, rust, a dirty blue and soot. They colour cloth that is drawn almost white. */
	static final int[] CLOTHS = {0xFFCDBB94, 0xFF7F8A58, 0xFFA5623E, 0xFF667F8E, 0xFF5A5049};
	/** Undyed or soot: nobody dyes a bandage. */
	private static final int[] WRAPPINGS = {0xFFCDBB94, 0xFFB09C78, 0xFF6E6257};
	private static final int[] SKINS = {0xFFFFFFFF, 0xFFEBDCD0, 0xFFFFF1DC, 0xFFD6C5B4};
	private static final int[] HAIRS = {0xFF4A3226, 0xFF2C2421, 0xFF8C8378};

	static Attire of(int look) {
		var choice = new Object() {
			private int next;

			int among(int count) {
				return Math.floorMod(Mth.murmurHash3Mixer(look * 31 + 0x5EED + 0x9E3779B9 * ++next), count);
			}

			int among(int[] colours) {
				return colours[among(colours.length)];
			}
		};
		return new Attire(Math.floorMod(look, 5), Math.floorMod(look, 4), 1 + choice.among(4), choice.among(5), choice.among(4), 0.75F + 0.1F * choice.among(5),
				choice.among(SKINS), choice.among(HAIRS), choice.among(CLOTHS), choice.among(CLOTHS), choice.among(CLOTHS), choice.among(WRAPPINGS));
	}

	/** Which piece it wears there. The skin is always the same piece. */
	int worn(Slot slot) {
		return switch (slot) {
			case SKIN -> NOTHING;
			case HAIR -> hair;
			case SHOULDERS -> shoulders;
			case BODY -> body;
			case HIPS -> hips;
			case WRAPS -> wraps;
		};
	}

	int colour(Slot slot) {
		return switch (slot) {
			case SKIN -> skinTone;
			case HAIR -> hairTone;
			case SHOULDERS -> shouldersCloth;
			case BODY -> bodyCloth;
			case HIPS -> hipsCloth;
			case WRAPS -> wrapsCloth;
		};
	}

	/** Each has a colour of its own, and is therefore drawn by itself. */
	enum Slot {
		SKIN, HAIR, SHOULDERS, BODY, HIPS, WRAPS
	}
}
