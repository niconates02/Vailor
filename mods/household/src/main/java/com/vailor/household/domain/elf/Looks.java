package com.vailor.household.domain.elf;

import java.util.Arrays;
import java.util.List;
import java.util.random.RandomGenerator;

/** What an elf looks like. The order is saved in worlds: add only at the end. */
public record Looks(Skin skin, Eyes eyes, Cloth cloth) {
	/** The first six took the places of hazel, moss, clay, soot, barley and beet, which nobody wears any more. */
	public enum Skin {
		TAN, OLIVE, DUST, UMBER, PARCHMENT, ASHEN, SALLOW, WAXEN, GREIGE, BONE,
		ASH(Kind.PALE), BIRCHEN(Kind.PALE), CHALK(Kind.PALE), LICHEN(Kind.PALE),
		RUSSET(Kind.DAPPLED), FAWN(Kind.DAPPLED), LOAM(Kind.DAPPLED), HONEY(Kind.DAPPLED);

		private final Kind kind;

		Skin() {
			this(Kind.COMMON);
		}

		Skin(Kind kind) {
			this.kind = kind;
		}
	}

	/** Of amber, fern, cornflower, plum, copper and honeydew, only the first is left. */
	public enum Eyes {
		AMBER, HAZEL, WATER, GREY, PEAT, CLOUDED,
		RESIN(Kind.PALE), DULL_RESIN(Kind.PALE),
		LEAF_GOLD(Kind.DAPPLED), BARK(Kind.DAPPLED);

		private final Kind kind;

		Eyes() {
			this(Kind.COMMON);
		}

		Eyes(Kind kind) {
			this.kind = kind;
		}
	}

	public enum Cloth {
		FLOUR_SACK, OLD_CURTAIN, PATCHED_APRON, TEA_TOWEL, QUILT, POTATO_SACKING,
		GREY_BARK(Kind.PALE), HANGING_MOSS(Kind.PALE), WITHERED_LEAVES(Kind.PALE),
		ORANGE_LEAVES(Kind.DAPPLED), RED_LEAVES(Kind.DAPPLED), YELLOW_LEAVES(Kind.DAPPLED), POPLAR_BARK(Kind.DAPPLED);

		private final Kind kind;

		Cloth() {
			this(Kind.COMMON);
		}

		Cloth(Kind kind) {
			this.kind = kind;
		}
	}

	public static final Looks PLAIN = new Looks(Skin.TAN, Eyes.AMBER, Cloth.FLOUR_SACK);

	/** Its skin tells what people it is of. */
	public Kind kind() {
		return skin.kind;
	}

	public static Looks any(Kind kind, RandomGenerator dice) {
		return new Looks(any(Arrays.stream(Skin.values()).filter(one -> one.kind == kind).toList(), dice), any(Arrays.stream(Eyes.values()).filter(one -> one.kind == kind).toList(), dice),
				any(Arrays.stream(Cloth.values()).filter(one -> one.kind == kind).toList(), dice));
	}

	private static <T> T any(List<T> all, RandomGenerator dice) {
		return all.get(dice.nextInt(all.size()));
	}

	/** Everything about it one of the two has as well. Of two peoples it takes after one, and altogether. */
	public static Looks childOf(Looks one, Looks other, RandomGenerator dice) {
		if (one.kind() != other.kind()) {
			return dice.nextBoolean() ? one : other;
		}
		return new Looks(dice.nextBoolean() ? one.skin : other.skin, dice.nextBoolean() ? one.eyes : other.eyes, dice.nextBoolean() ? one.cloth : other.cloth);
	}

	public int encode() {
		return skin.ordinal() | eyes.ordinal() << 8 | cloth.ordinal() << 16;
	}

	/** Anything unknown, from a newer version say, is worn as something known. */
	public static Looks decode(int code) {
		return new Looks(at(Skin.values(), code), at(Eyes.values(), code >> 8), at(Cloth.values(), code >> 16));
	}

	private static <T> T at(T[] all, int code) {
		return all[(code & 0xFF) % all.length];
	}
}
