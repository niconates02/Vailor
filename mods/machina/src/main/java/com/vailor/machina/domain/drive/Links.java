package com.vailor.machina.domain.drive;

import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** Which parts touch each other so that one turns the other. Always true both ways round. */
final class Links {
	private static final Side[] SIDES = Side.values();

	private Links() {
	}

	/** Reports each neighbour that turns with the part at {@code from}, always in the same order. */
	static void of(Spot from, Function<Spot, @Nullable Part> parts, BiConsumer<Spot, Ratio> found) {
		Part part = parts.apply(from);
		if (part == null) {
			return;
		}
		for (Side side : SIDES) {
			Ratio mine = part.sockets().get(side);
			if (mine == null) {
				continue;
			}
			Spot to = from.towards(side);
			Part next = parts.apply(to);
			Ratio theirs = next == null ? null : next.sockets().get(side.opposite());
			if (theirs != null) {
				found.accept(to, mine.then(theirs));
			}
		}
		if (part.teeth() != Part.Teeth.NONE) {
			teeth(from, part, parts, found);
		}
		if (!part.edges().isEmpty()) {
			belts(from, part, parts, found);
		}
	}

	private static void belts(Spot from, Part part, Function<Spot, @Nullable Part> parts, BiConsumer<Spot, Ratio> found) {
		for (Side side : SIDES) {
			for (int rise = 0; rise <= 1; rise++) {
				if (!part.edges().contains(new Edge(side, rise))) {
					continue;
				}
				for (int theirs = 0; theirs <= 1; theirs++) {
					Spot to = from.towards(side).towards(Side.UP, rise - theirs);
					Part next = parts.apply(to);
					if (next != null && next.edges().contains(new Edge(side.opposite(), theirs))) {
						found.accept(to, Ratio.SAME);
					}
				}
			}
		}
	}

	private static void teeth(Spot from, Part part, Function<Spot, @Nullable Part> parts, BiConsumer<Spot, Ratio> found) {
		for (Side side : SIDES) {
			if (side.axis() == part.axis()) {
				continue;
			}
			Spot beside = from.towards(side);
			if (part.teeth() == Part.Teeth.SMALL && meshes(parts.apply(beside), part.axis(), Part.Teeth.SMALL)) {
				found.accept(beside, Ratio.REVERSED);
			}
			for (Side turn : SIDES) {
				if (turn.axis() == part.axis() || turn.axis().ordinal() <= side.axis().ordinal()) {
					continue;
				}
				Spot diagonal = beside.towards(turn);
				boolean large = part.teeth() == Part.Teeth.LARGE;
				if (meshes(parts.apply(diagonal), part.axis(), large ? Part.Teeth.SMALL : Part.Teeth.LARGE)) {
					found.accept(diagonal, new Ratio(true, large ? 1 : -1));
				}
			}
		}
	}

	private static boolean meshes(@Nullable Part other, Axis axis, Part.Teeth teeth) {
		return other != null && other.axis() == axis && other.teeth() == teeth;
	}
}
