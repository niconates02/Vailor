package com.vailor.kingdom.domain.person;

import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Something that happened to a person.
 *
 * @param about who it concerns, if anyone
 * @param detail a name or a place, for telling it later
 * @param at the game time it happened
 * @param strength how much it means now, from 0 to 1
 */
public record Memory(Kind kind, @Nullable UUID about, String detail, long at, double strength) {
	/** The names are saved, so they never change. */
	public enum Kind {
		ARRIVED(1, 6, 0.2, true),
		FED(0.5, 3, 0, true),
		/** Given something they are especially fond of. */
		TREATED(0.7, 6, 0, true),
		GIVEN_BED(0.6, 5, 0, true),
		SAVED(1, 20, 0.5, true),
		SAVED_SOMEONE(0.8, 8, 0, true),
		JOURNEY(0.8, 8, 0.15, true),
		GOOD_TALK(0.4, 1.5, 0, true),
		HURT_BY(0.8, 5, 0, false),
		ATTACKED(0.8, 4, 0, false),
		WENT_HUNGRY(0.5, 2, 0, false),
		LOST_BED(0.6, 3, 0, false),
		/** Given a higher rank for what they did. */
		PROMOTED(0.9, 8, 0.15, true),
		/** The bell was rung, and the town saw it through. */
		ALARM(0.8, 3, 0, false),
		/** The ruler did what they had asked for. */
		GRANTED(1, 12, 0.3, true),
		/** Ate, danced and told stories with everyone. */
		FEASTED(0.9, 3, 0, true),
		/** Fell out with someone. */
		QUARRELLED(0.6, 2, 0, false),
		MADE_UP(0.6, 5, 0, true),
		/** Someone they knew died. */
		LOSS(1, 6, 0.3, false);

		private final double impact;
		private final double halfLife;
		private final double remains;
		private final boolean good;

		Kind(double impact, double halfLifeDays, double remains, boolean good) {
			this.impact = impact;
			this.halfLife = halfLifeDays * 24000;
			this.remains = remains;
			this.good = good;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** What it means at first, for someone it matters to fully. */
		public double impact() {
			return impact;
		}

		/** The strength it never falls below. Zero for things that are forgotten in the end. */
		public double remains() {
			return remains;
		}

		public boolean isGood() {
			return good;
		}
	}

	private static final double FORGOTTEN_BELOW = 0.05;

	Memory faded(double ticks, Temper temper) {
		double lasts = kind.halfLife * (kind.good ? temper.gratitude() : temper.grudge());
		double now = strength * Math.pow(0.5, ticks / lasts);
		return new Memory(kind, about, detail, at, Math.max(now, Math.min(strength, kind.remains)));
	}

	boolean isForgotten() {
		return strength < FORGOTTEN_BELOW;
	}
}
