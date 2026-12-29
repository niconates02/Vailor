package com.vailor.household.domain.stock;

import com.vailor.household.domain.chore.Snag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Decides what to craft next so that there is always enough of everything that was asked for. What one
 * order lacks, another may be able to make, and that is made first.
 */
public final class Planner {
	/** One craft at a time would be a lot of walking. */
	public static final int MOST_AT_ONCE = 16;

	/**
	 * Something to keep in stock.
	 *
	 * @param squares for each square of the recipe that is not empty, the items that may lie there, the one shown first
	 * @param result what it makes, and {@code each} how many at a time
	 * @param have how many there are where they are kept
	 */
	public record Order(List<List<String>> squares, String result, int each, int wanted, int have) {
		public Order {
			squares = squares.stream().map(List::copyOf).toList();
		}
	}

	/** Either something to craft, or why there is nothing to craft. */
	public record Plan(int order, int times, List<String> squares, Snag.@Nullable Why why, String lacking) {
		static Plan stuck(int order, Snag.Why why, String lacking) {
			return new Plan(order, 0, List.of(), why, lacking);
		}

		public boolean isWork() {
			return why == null;
		}
	}

	private final List<Order> orders;
	private final Map<String, Integer> stock;

	/** @param stock everything that may be used, what the orders keep included */
	public Planner(List<Order> orders, Map<String, Integer> stock) {
		this.orders = List.copyOf(orders);
		this.stock = Map.copyOf(stock);
	}

	/** What to do for one order, which may be to work on another first. */
	public Plan plan(int order) {
		Order asked = orders.get(order);
		if (asked.have >= asked.wanted) {
			return Plan.stuck(order, Snag.Why.ENOUGH, asked.result);
		}
		int crafts = Math.ceilDiv(asked.wanted - asked.have, asked.each);
		return plan(order, crafts, new HashSet<>());
	}

	private Plan plan(int index, int crafts, Set<Integer> begun) {
		Order order = orders.get(index);
		begun.add(index);
		var left = new HashMap<String, Integer>();
		stock.forEach((item, count) -> left.put(item, count - kept(item, index)));
		var squares = new ArrayList<String>();
		var lacking = new ArrayList<List<String>>();
		for (List<String> may : order.squares) {
			String found = may.stream().filter(item -> left.getOrDefault(item, 0) > 0).findFirst().orElse(null);
			if (found == null) {
				lacking.add(may);
			} else {
				left.merge(found, -1, Integer::sum);
				squares.add(found);
			}
		}
		if (lacking.isEmpty()) {
			return new Plan(index, Math.min(Math.min(crafts, MOST_AT_ONCE), times(index, squares)), squares, null, "");
		}
		Plan why = null;
		for (List<String> may : lacking) {
			Plan first = makeFirst(index, may, lacking, begun);
			if (first.isWork()) {
				return first;
			}
			// Something nobody can make is worse news than something nobody has yet.
			why = why == null || first.why == Snag.Why.GOES_ROUND ? first : why;
		}
		return new Plan(index, 0, List.of(), why.why, why.lacking);
	}

	/** Lets another order make what is missing. */
	private Plan makeFirst(int index, List<String> may, List<List<String>> lacking, Set<Integer> begun) {
		Plan why = Plan.stuck(index, Snag.Why.LACKING, may.getFirst());
		int many = (int) lacking.stream().filter(may::equals).count();
		for (int other = 0; other < orders.size(); other++) {
			Order maker = orders.get(other);
			if (!may.contains(maker.result)) {
				continue;
			}
			if (begun.contains(other)) {
				if (why.why == Snag.Why.LACKING) {
					why = Plan.stuck(index, Snag.Why.GOES_ROUND, maker.result);
				}
				continue;
			}
			Plan first = plan(other, Math.ceilDiv(many, maker.each), new HashSet<>(begun));
			if (first.isWork()) {
				return first;
			}
			why = first;
		}
		return why;
	}

	private int times(int index, List<String> squares) {
		var each = new HashMap<String, Integer>();
		squares.forEach(item -> each.merge(item, 1, Integer::sum));
		return each.entrySet().stream().mapToInt(entry -> (stock.getOrDefault(entry.getKey(), 0) - kept(entry.getKey(), index)) / entry.getValue()).min().orElse(0);
	}

	/**
	 * How many of an item must not be used for an order: those another order keeps, if that one is in turn made
	 * from what this one makes. Otherwise ingots would be made into blocks and blocks into ingots for ever.
	 */
	private int kept(String item, int by) {
		int kept = 0;
		for (int other = 0; other < orders.size(); other++) {
			if (other != by && orders.get(other).result.equals(item) && isMadeFrom(other, orders.get(by).result, new HashSet<>())) {
				kept += orders.get(other).wanted;
			}
		}
		return kept;
	}

	private boolean isMadeFrom(int index, String item, Set<Integer> seen) {
		if (!seen.add(index)) {
			return false;
		}
		for (List<String> may : orders.get(index).squares) {
			if (may.contains(item)) {
				return true;
			}
			for (int other = 0; other < orders.size(); other++) {
				if (may.contains(orders.get(other).result) && isMadeFrom(other, item, seen)) {
					return true;
				}
			}
		}
		return false;
	}
}
