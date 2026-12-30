package com.vailor.machina.domain.metal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Everything known about metals and what becomes of them together. */
public final class MetalBook {
	/** A melt that is one clean metal. */
	public record Clean(String id, int meltsAt, int color, boolean alloy) {
	}

	/**
	 * What to add to a melt, and what that makes of it.
	 *
	 * @param pieces the same as {@code missing}, but told as whole metals, gems and alloys
	 */
	public record Advice(String alloy, Mix missing, Map<String, Integer> pieces) {
	}

	private final Map<String, Substance> substances = new LinkedHashMap<>();
	private final Map<String, Alloy> alloys = new LinkedHashMap<>();
	/** Each alloy in its smallest whole numbers of substances. */
	private final Map<String, Mix> recipes = new LinkedHashMap<>();

	/** An alloy may be made of others, which come before it. */
	public MetalBook(Collection<Substance> substances, Collection<Alloy> alloys) {
		substances.forEach(s -> this.substances.put(s.id(), s));
		for (Alloy alloy : alloys) {
			// Three levels of alloys in alloys, all in quarters, still divide into whole grains.
			Mix whole = Mix.EMPTY;
			int parts = alloy.parts().values().stream().mapToInt(Integer::intValue).sum();
			int common = 1;
			for (String part : alloy.parts().keySet()) {
				if (!knows(part)) {
					throw new IllegalArgumentException(alloy.id() + " is made of " + part + ", which is not known");
				}
				common *= recipes.containsKey(part) ? recipes.get(part).total() : 1;
			}
			for (Map.Entry<String, Integer> part : alloy.parts().entrySet()) {
				whole = whole.plus(made(part.getKey(), part.getValue() * common));
			}
			if (this.substances.containsKey(alloy.id()) || whole.total() != parts * common) {
				throw new IllegalArgumentException("bad alloy " + alloy.id());
			}
			int divisor = whole.grains().values().stream().reduce(0, MetalBook::commonDivisor);
			Map<String, Integer> smallest = new TreeMap<>();
			whole.grains().forEach((id, amount) -> smallest.put(id, amount / divisor));
			Mix recipe = new Mix(smallest);
			if (Worth.NUGGET % recipe.total() != 0) {
				throw new IllegalArgumentException("a nugget of " + alloy.id() + " does not divide into whole grains");
			}
			this.alloys.put(alloy.id(), alloy);
			recipes.put(alloy.id(), recipe);
		}
	}

	private static int commonDivisor(int a, int b) {
		return b == 0 ? a : commonDivisor(b, a % b);
	}

	public Collection<Substance> substances() {
		return Collections.unmodifiableCollection(substances.values());
	}

	public Collection<Alloy> alloys() {
		return Collections.unmodifiableCollection(alloys.values());
	}

	/** Whether there is any of this in that. */
	public boolean holds(String id, String substance) {
		return made(id, Worth.INGOT).of(substance) > 0;
	}

	public boolean knows(String id) {
		return substances.containsKey(id) || alloys.containsKey(id);
	}

	/** So much of a substance or an alloy, as what it is made of. */
	public Mix made(String id, int grains) {
		Mix recipe = recipes.get(id);
		if (recipe == null) {
			if (!substances.containsKey(id)) {
				throw new IllegalArgumentException("not known: " + id);
			}
			return Mix.of(id, grains);
		}
		if (grains % recipe.total() != 0) {
			throw new IllegalArgumentException(grains + " grains of " + id + " cannot be divided");
		}
		Map<String, Integer> parts = new TreeMap<>();
		recipe.grains().forEach((part, share) -> parts.put(part, share * (grains / recipe.total())));
		return new Mix(parts);
	}

	/** The metal this is, if it is one metal or has exactly the parts of an alloy. */
	public Optional<Clean> clean(Mix mix) {
		if (mix.isEmpty()) {
			return Optional.empty();
		}
		if (mix.grains().size() == 1) {
			return Optional.of(substances.get(mix.grains().keySet().iterator().next()))
					.filter(s -> s.kind() == Substance.Kind.METAL).map(s -> new Clean(s.id(), s.meltsAt(), s.color(), false));
		}
		for (Alloy alloy : alloys.values()) {
			Mix recipe = recipes.get(alloy.id());
			if (recipe.grains().keySet().equals(mix.grains().keySet()) && recipe.grains().entrySet().stream()
					.allMatch(part -> mix.of(part.getKey()) * recipe.total() == part.getValue() * mix.total())) {
				return Optional.of(new Clean(alloy.id(), alloy.meltsAt(), alloy.color(), true));
			}
		}
		return Optional.empty();
	}

	/** Metals that do not belong together stay liquid only while the hardest of them does. */
	public int meltsAt(Mix mix) {
		return clean(mix).map(Clean::meltsAt).orElseGet(() -> mix.grains().keySet().stream().map(substances::get)
				.filter(s -> s.kind() == Substance.Kind.METAL).mapToInt(Substance::meltsAt).max().orElse(0));
	}

	/** Whether all of it is gems and dusts, which wait for a metal. */
	public boolean waits(Mix mix) {
		return mix.grains().keySet().stream().noneMatch(id -> substances.get(id).kind() == Substance.Kind.METAL);
	}

	/** A clean metal has its own color. Anything else is a dull mixture of the colors in it. */
	public int color(Mix mix) {
		Optional<Clean> clean = clean(mix);
		if (clean.isPresent() || mix.isEmpty()) {
			return clean.map(Clean::color).orElse(0);
		}
		int[] sum = new int[3];
		mix.grains().forEach((id, amount) -> {
			for (int i = 0; i < 3; i++) {
				sum[i] += (substances.get(id).color() >> 16 - 8 * i & 255) * amount;
			}
		});
		int gray = (sum[0] + sum[1] + sum[2]) / 3;
		int color = 0;
		for (int one : sum) {
			color = color << 8 | (one + 2 * gray) / 3 * 3 / 5 / mix.total();
		}
		return color;
	}

	/**
	 * What would make alloys of this mix, the least addition first.
	 *
	 * @param piece only whole pieces of this many grains are added
	 * @param room the most grains there may be in the end
	 */
	public List<Advice> advice(Mix mix, int piece, int room) {
		List<Advice> found = new ArrayList<>();
		for (Alloy alloy : alloys.values()) {
			missing(mix, alloy, piece, room).ifPresent(found::add);
		}
		found.sort((a, b) -> Integer.compare(a.missing().total(), b.missing().total()));
		return found;
	}

	private Optional<Advice> missing(Mix mix, Alloy alloy, int piece, int room) {
		Mix recipe = recipes.get(alloy.id());
		if (!recipe.grains().keySet().containsAll(mix.grains().keySet())) {
			return Optional.empty();
		}
		for (int total = mix.total(); total <= room; total += piece) {
			if (total == 0 || total % recipe.total() != 0) {
				continue;
			}
			Map<String, Integer> missing = new TreeMap<>();
			boolean fits = true;
			for (Map.Entry<String, Integer> part : recipe.grains().entrySet()) {
				int more = part.getValue() * (total / recipe.total()) - mix.of(part.getKey());
				fits &= more >= 0;
				missing.put(part.getKey(), Math.max(0, more));
			}
			if (fits) {
				Mix all = new Mix(missing);
				List<String> alloyed = alloy.parts().keySet().stream().filter(alloys::containsKey).sorted().toList();
				Optional<Map<String, Integer>> pieces = pieces(all, alloyed, piece);
				if (pieces.isPresent()) {
					return Optional.of(new Advice(alloy.id(), all, pieces.get()));
				}
			}
		}
		return Optional.empty();
	}

	/** Puts a mix together from whole pieces, as many of them alloys as will go, for the rest may be no whole number. */
	private Optional<Map<String, Integer>> pieces(Mix mix, List<String> alloyed, int piece) {
		if (alloyed.isEmpty()) {
			return mix.grains().values().stream().allMatch(amount -> amount % piece == 0) ? Optional.of(mix.grains()) : Optional.empty();
		}
		String first = alloyed.getFirst();
		List<String> others = alloyed.subList(1, alloyed.size());
		for (int amount = mix.total() / piece * piece; amount >= 0; amount -= piece) {
			Map<String, Integer> left = new TreeMap<>(mix.grains());
			boolean fits = true;
			for (Map.Entry<String, Integer> part : made(first, amount).grains().entrySet()) {
				int rest = left.getOrDefault(part.getKey(), 0) - part.getValue();
				fits &= rest >= 0;
				left.put(part.getKey(), Math.max(0, rest));
			}
			Optional<Map<String, Integer>> rest = fits ? pieces(new Mix(left), others, piece) : Optional.empty();
			if (rest.isPresent()) {
				Map<String, Integer> all = new LinkedHashMap<>();
				if (amount > 0) {
					all.put(first, amount);
				}
				all.putAll(rest.get());
				return Optional.of(all);
			}
		}
		return Optional.empty();
	}
}
