package com.vailor.kingdom.domain.work;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Decides what a maker makes next: what the town is shortest of, out of what it can spare. */
public final class Workshop {
	/** The most made in one go. */
	public static final int BATCH = 8;

	/** What to do next. */
	public sealed interface Plan {
	}

	/** @param takes everything to fetch first, fuel included, and {@code fuel} what of it is burnt */
	public record Make(Formula formula, int times, Map<String, Integer> takes, @Nullable String fuel) implements Plan {
	}

	/** So much there is of something, and at {@code most} they stop. */
	public record Kept(String item, int have, int most) {
	}

	/** There is enough of everything already. */
	public record Enough(List<Kept> kept) implements Plan {
	}

	/** Something is wanted and could not be made. */
	public record Lacks(Craft craft, String item) implements Plan {
	}

	private record Want(Formula formula, int amount, double urgency) {
	}

	private Workshop() {
	}

	/** @param fuels how many pieces one of each kind of fuel does */
	public static Plan next(List<Formula> formulas, Stock stock, Map<String, Integer> fuels) {
		List<Want> wants = wants(formulas, stock);
		Lacks lacks = null;
		int leastMissing = Integer.MAX_VALUE;
		for (Want want : wants) {
			Make made = make(want, stock, fuels);
			if (made != null) {
				return made;
			}
			List<String> missing = missing(want.formula, stock, fuels);
			if (missing.size() < leastMissing) {
				leastMissing = missing.size();
				lacks = new Lacks(want.formula.craft(), missing.isEmpty() ? want.formula.needs().getFirst().getFirst() : missing.getFirst());
			}
		}
		return lacks == null ? new Enough(kept(formulas, stock)) : lacks;
	}

	/** What there is of all they make, the most first. */
	private static List<Kept> kept(List<Formula> formulas, Stock stock) {
		var kept = new ArrayList<Kept>();
		var counted = new HashSet<Craft>();
		for (Formula formula : formulas) {
			String item = formula.makes();
			Craft craft = formula.craft();
			if (stock.keeps().containsKey(item)) {
				kept.add(new Kept(item, stock.of(item), stock.kept(item)));
			} else if (formula.unasked() && (!craft.together() || counted.add(craft))) {
				List<String> alike = craft.together() ? formulas.stream().filter(other -> other.unasked() && other.craft().equals(craft)).map(Formula::makes).distinct().toList() : List.of(item);
				kept.add(new Kept(alike.stream().max(Comparator.comparingInt(stock::of)).orElse(item), alike.stream().mapToInt(stock::of).sum(), craft.keep()));
			}
		}
		return kept.stream().distinct().filter(one -> one.have > 0).sorted(Comparator.comparingInt(Kept::have).reversed()).toList();
	}

	/** The most wanted first. What was asked for by the ruler comes before what is made as a matter of course. */
	private static List<Want> wants(List<Formula> formulas, Stock stock) {
		var totals = new HashMap<Craft, Integer>();
		formulas.stream().filter(Formula::unasked).map(formula -> Map.entry(formula.craft(), formula.makes())).distinct()
				.forEach(made -> totals.merge(made.getKey(), stock.of(made.getValue()), Integer::sum));
		var wants = new ArrayList<Want>();
		for (Formula formula : formulas) {
			Craft craft = formula.craft();
			int asked = stock.lacking(formula.makes());
			if (asked > 0) {
				wants.add(new Want(formula, asked, 1 + (double) asked / stock.kept(formula.makes())));
			} else if (formula.unasked() && !stock.keeps().containsKey(formula.makes())) {
				int have = craft.together() ? totals.getOrDefault(craft, 0) : stock.of(formula.makes());
				if (have < craft.keep()) {
					wants.add(new Want(formula, craft.keep() - have, (double) (craft.keep() - have) / craft.keep()));
				}
			}
		}
		wants.sort((one, other) -> Double.compare(other.urgency, one.urgency));
		return wants;
	}

	private static @Nullable Make make(Want want, Stock stock, Map<String, Integer> fuels) {
		int most = Math.min(BATCH, (want.amount + want.formula.count() - 1) / want.formula.count());
		for (int times = most; times > 0; times--) {
			Map<String, Integer> takes = takes(want.formula, times, stock);
			if (takes == null) {
				continue;
			}
			if (!want.formula.craft().fuel()) {
				return new Make(want.formula, times, takes, null);
			}
			String fuel = fuel(times, stock, fuels, takes);
			if (fuel != null) {
				takes.merge(fuel, units(times, fuels.get(fuel)), Integer::sum);
				return new Make(want.formula, times, takes, fuel);
			}
		}
		return null;
	}

	/** For each ingredient the one there is most of. @return null if there is not enough */
	private static @Nullable Map<String, Integer> takes(Formula formula, int times, Stock stock) {
		var takes = new HashMap<String, Integer>();
		for (List<String> choices : formula.needs()) {
			String best = null;
			int most = times - 1;
			for (String choice : choices) {
				int left = stock.spare(choice) - takes.getOrDefault(choice, 0);
				if (left > most && !choice.equals(formula.makes())) {
					best = choice;
					most = left;
				}
			}
			if (best == null) {
				return null;
			}
			takes.merge(best, times, Integer::sum);
		}
		return takes;
	}

	/** The fuel that wastes the least, then the one there is most of. */
	private static @Nullable String fuel(int times, Stock stock, Map<String, Integer> fuels, Map<String, Integer> takes) {
		String best = null;
		int leastWaste = Integer.MAX_VALUE;
		for (var fuel : fuels.entrySet()) {
			int units = units(times, fuel.getValue()), waste = units * fuel.getValue() - times;
			int left = stock.spare(fuel.getKey()) - takes.getOrDefault(fuel.getKey(), 0);
			if (left >= units && (waste < leastWaste || waste == leastWaste && stock.of(fuel.getKey()) > stock.of(best))) {
				best = fuel.getKey();
				leastWaste = waste;
			}
		}
		return best;
	}

	private static int units(int times, int each) {
		return (times + each - 1) / each;
	}

	private static List<String> missing(Formula formula, Stock stock, Map<String, Integer> fuels) {
		var missing = new ArrayList<String>();
		var taken = new HashMap<String, Integer>();
		for (List<String> choices : formula.needs()) {
			var found = choices.stream().filter(choice -> stock.spare(choice) > taken.getOrDefault(choice, 0)).findFirst();
			found.ifPresentOrElse(choice -> taken.merge(choice, 1, Integer::sum), () -> missing.add(choices.getFirst()));
		}
		if (missing.isEmpty() && formula.craft().fuel()) {
			fuels.keySet().stream().sorted().findFirst().ifPresent(missing::add);
		}
		return missing;
	}
}
