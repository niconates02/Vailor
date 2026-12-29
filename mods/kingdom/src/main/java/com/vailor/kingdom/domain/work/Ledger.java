package com.vailor.kingdom.domain.work;

import java.util.Map;
import java.util.TreeMap;

/**
 * What the town's work made and used up, by day. Goods only ever change hands otherwise, so what is
 * in the world now is what was there before plus {@link #balance}.
 */
public final class Ledger {
	private static final long DAY = 24000;

	/** What went in and out on one day. */
	public record Day(long number, Map<String, Integer> made, Map<String, Integer> used) {
		public static final Day NONE = new Day(-1, Map.of(), Map.of());

		public Day {
			made = new TreeMap<>(made);
			used = new TreeMap<>(used);
		}
	}

	private Day today;
	private Day yesterday;
	/** Since the server started. Not saved. */
	private final Map<String, Integer> balance = new TreeMap<>();

	public Ledger() {
		this(Day.NONE, Day.NONE);
	}

	public Ledger(Day today, Day yesterday) {
		this.today = today;
		this.yesterday = yesterday;
	}

	public void made(String item, int count, long now) {
		if (count > 0) {
			turn(now);
			today.made.merge(item, count, Integer::sum);
			balance.merge(item, count, Integer::sum);
		}
	}

	public void used(String item, int count, long now) {
		if (count > 0) {
			turn(now);
			today.used.merge(item, count, Integer::sum);
			balance.merge(item, -count, Integer::sum);
		}
	}

	private void turn(long now) {
		long day = Math.floorDiv(now, DAY);
		if (day != today.number) {
			yesterday = day == today.number + 1 ? today : Day.NONE;
			today = new Day(day, Map.of(), Map.of());
		}
	}

	public Day today() {
		return today;
	}

	public Day yesterday() {
		return yesterday;
	}

	public Map<String, Integer> balance() {
		return Map.copyOf(balance);
	}
}
