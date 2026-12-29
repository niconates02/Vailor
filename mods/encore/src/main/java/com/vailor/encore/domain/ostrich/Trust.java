package com.vailor.encore.domain.ostrich;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What one animal thinks of each player who has fed it. Won slowly by hand-feeding, lost at once by hurting it. */
public final class Trust {
	/**
	 * @param needed     meals until it belongs to the player
	 * @param mealsPerDay meals from one player that count on the same day
	 */
	public record Rules(int needed, int mealsPerDay) {
		public Rules {
			if (needed <= 0 || mealsPerDay <= 0) {
				throw new IllegalArgumentException("trust must be winnable");
			}
		}
	}

	public enum Answer {
		/** Had enough from this player today. The food is not taken. */
		NOT_TODAY,
		WARMED,
		WON
	}

	/** One player's standing. {@code day} is the last day a meal counted. */
	public record Standing(int meals, long day, int today) {
	}

	private final Rules rules;
	private final Map<UUID, Standing> standings = new HashMap<>();

	public Trust(Rules rules, Map<UUID, Standing> remembered) {
		this.rules = rules;
		standings.putAll(remembered);
	}

	public Answer feed(UUID player, long day) {
		Standing before = standings.getOrDefault(player, new Standing(0, day, 0));
		int today = before.day() == day ? before.today() : 0;
		if (today >= rules.mealsPerDay()) {
			return Answer.NOT_TODAY;
		}
		Standing after = new Standing(before.meals() + 1, day, today + 1);
		standings.put(player, after);
		return after.meals() >= rules.needed() ? Answer.WON : Answer.WARMED;
	}

	/** This player hurt it. */
	public void betray(UUID player) {
		standings.remove(player);
	}

	/** 0 for a stranger, 1 once won. */
	public double of(UUID player) {
		Standing standing = standings.get(player);
		return standing == null ? 0 : Math.min(1, standing.meals() / (double) rules.needed());
	}

	public Map<UUID, Standing> standings() {
		return Map.copyOf(standings);
	}
}
