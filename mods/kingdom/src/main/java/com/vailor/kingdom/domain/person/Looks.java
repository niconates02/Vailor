package com.vailor.kingdom.domain.person;

import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;

/** How a person looks, as a choice for each layer they are drawn from. Names are saved, so they never change. */
public record Looks(Build build, Age age, Skin skin, Eyes eyes, HairStyle hair, HairColour hairColour, Beard beard,
		Top top, Cloth topColour, Bottom bottom, Cloth bottomColour) {
	public enum Build { SLIM, BROAD }

	public enum Age { YOUNG, GROWN, OLD }

	public enum Skin {
		PORCELAIN(0xF6D9C2), FAIR(0xEBC0A0), ROSY(0xE3AE90), TAN(0xCF9A70), OLIVE(0xBB8A5C), BRONZE(0xA06D42), UMBER(0x7B4D2E), EBONY(0x57351F);

		private final int colour;

		Skin(int colour) {
			this.colour = colour;
		}

		public int colour() {
			return colour;
		}
	}

	public enum Eyes { BROWN, GREEN, BLUE, GREY, AMBER }

	public enum HairStyle { CROPPED, PARTED, SHAGGY, BOB, LONG, PONYTAIL, BUN, CURLY, BRAIDS, BALD }

	public enum HairColour {
		BLACK(0x2B2523), DARK_BROWN(0x4A3122), BROWN(0x6E4A2C), CHESTNUT(0x87482A), GINGER(0xB9612B), SAND(0xBF9A5C), FLAXEN(0xE0C684),
		GREY(0x9A9893), WHITE(0xDFDCD3);

		private final int colour;

		HairColour(int colour) {
			this.colour = colour;
		}

		public int colour() {
			return colour;
		}
	}

	public enum Beard { NONE, STUBBLE, SHORT, FULL, MOUSTACHE }

	public enum Top { TUNIC, VEST, LACED, SMOCK, WRAP }

	public enum Bottom { TROUSERS, PATCHED, BREECHES, SKIRT }

	/** Plant and earth dyes: softer than wool blocks. */
	public enum Cloth {
		LINEN(0xD9CDB0), OATMEAL(0xB7A27E), RUST(0xA8532F), MADDER(0x9A3B36), OCHRE(0xC7963A), MOSS(0x6F7D3A), PINE(0x3F6247),
		TEAL(0x3F7576), WOAD(0x46638F), INDIGO(0x3D4270), PLUM(0x6D4163), BARK(0x5F4632), SLATE(0x5B6066), COAL(0x3A3839);

		private final int colour;

		Cloth(int colour) {
			this.colour = colour;
		}

		public int colour() {
			return colour;
		}
	}

	/** Which of the usual fashions someone follows. Only used to choose looks and a name that suit each other. */
	public enum Style { FEMININE, MASCULINE }

	public static final Looks PLAIN = new Looks(Build.SLIM, Age.GROWN, Skin.TAN, Eyes.BROWN, HairStyle.CROPPED, HairColour.BROWN,
			Beard.NONE, Top.TUNIC, Cloth.LINEN, Bottom.TROUSERS, Cloth.BARK);

	private static final List<HairStyle> FEMININE_HAIR = List.of(HairStyle.BOB, HairStyle.LONG, HairStyle.PONYTAIL, HairStyle.BUN,
			HairStyle.BRAIDS, HairStyle.CURLY, HairStyle.PARTED, HairStyle.LONG);
	private static final List<HairStyle> MASCULINE_HAIR = List.of(HairStyle.CROPPED, HairStyle.PARTED, HairStyle.SHAGGY, HairStyle.CURLY,
			HairStyle.PONYTAIL, HairStyle.CROPPED, HairStyle.SHAGGY, HairStyle.BALD);
	/** Greys come with age. */
	private static final int YOUTHFUL_COLOURS = 7;
	private static final int DARK_COLOURS = 3;

	public static Looks random(RandomGenerator random, Style style) {
		boolean feminine = style == Style.FEMININE;
		Age age = random.nextInt(5) == 0 ? Age.OLD : random.nextInt(3) == 0 ? Age.YOUNG : Age.GROWN;
		HairStyle hair = pick(random, feminine ? FEMININE_HAIR : MASCULINE_HAIR);
		if (hair == HairStyle.BALD && age == Age.YOUNG) {
			hair = HairStyle.CROPPED;
		}
		Skin skin = pick(random, Skin.values());
		// Fair hair on dark skin is seen, but seldom.
		boolean anyColour = skin.ordinal() < Skin.OLIVE.ordinal() || random.nextInt(8) == 0;
		HairColour colour = age == Age.OLD ? pick(random, List.of(HairColour.GREY, HairColour.WHITE))
				: HairColour.values()[random.nextInt(anyColour ? YOUTHFUL_COLOURS : DARK_COLOURS)];
		Beard beard = feminine ? Beard.NONE : age == Age.YOUNG ? pick(random, List.of(Beard.NONE, Beard.NONE, Beard.STUBBLE)) : pick(random, Beard.values());
		Bottom bottom = feminine && random.nextInt(2) == 0 ? Bottom.SKIRT
				: pick(random, List.of(Bottom.TROUSERS, Bottom.PATCHED, Bottom.BREECHES));
		Cloth topColour = pick(random, Cloth.values());
		Cloth bottomColour = pick(random, Cloth.values());
		while (bottomColour == topColour) {
			bottomColour = pick(random, Cloth.values());
		}
		return new Looks(random.nextInt(feminine ? 4 : 2) == 0 ? Build.BROAD : Build.SLIM, age, skin,
				pick(random, Eyes.values()), hair, colour, beard, pick(random, Top.values()), topColour, bottom, bottomColour);
	}

	private static <T> T pick(RandomGenerator random, T[] from) {
		return from[random.nextInt(from.length)];
	}

	private static <T> T pick(RandomGenerator random, List<T> from) {
		return from.get(random.nextInt(from.size()));
	}

	/** In how many ways two people are different, of those that show from across a field. */
	public int differences(Looks other) {
		int count = 0;
		count += build == other.build ? 0 : 1;
		count += skin == other.skin ? 0 : 1;
		count += hair == other.hair ? 0 : 1;
		count += hairColour == other.hairColour ? 0 : 1;
		count += beard == other.beard ? 0 : 1;
		count += topColour == other.topColour ? 0 : 1;
		count += top == other.top ? 0 : 1;
		count += bottomColour == other.bottomColour ? 0 : 1;
		return count;
	}

	/** One short word per layer, for sending to clients. */
	public String encode() {
		return String.join(" ", List.of(name(build), name(age), name(skin), name(eyes), name(hair), name(hairColour), name(beard), name(top),
				name(topColour), name(bottom), name(bottomColour)));
	}

	/** Anything unknown or missing comes out plain. */
	public static Looks decode(String encoded) {
		String[] words = encoded.split(" ");
		return new Looks(read(words, 0, PLAIN.build), read(words, 1, PLAIN.age), read(words, 2, PLAIN.skin), read(words, 3, PLAIN.eyes),
				read(words, 4, PLAIN.hair), read(words, 5, PLAIN.hairColour), read(words, 6, PLAIN.beard), read(words, 7, PLAIN.top),
				read(words, 8, PLAIN.topColour), read(words, 9, PLAIN.bottom), read(words, 10, PLAIN.bottomColour));
	}

	private static <E extends Enum<E>> E read(String[] words, int at, E otherwise) {
		return at < words.length ? byName(words[at], otherwise) : otherwise;
	}

	public static <E extends Enum<E>> E byName(String name, E otherwise) {
		for (E value : otherwise.getDeclaringClass().getEnumConstants()) {
			if (name(value).equals(name)) {
				return value;
			}
		}
		return otherwise;
	}

	public static String name(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}
}
