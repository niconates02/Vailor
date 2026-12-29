package com.vailor.kingdom.domain.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Decides whether anyone would come to live here, and when. */
public final class Arrivals {
	/** The most people a realm draws by itself. */
	public static final int LIMIT = 20;
	/** People need this many meals in store for everyone already here. The first arrival brings their own. */
	public static final int MEALS_EACH = 4;
	private static final int TALKED_ABOUT_FROM = 4;
	/** Nobody comes this soon after someone was struck down, unless the place is guarded or warded. */
	private static final long TROUBLE_LASTS = 2 * 24000;
	private static final long DAY = 24000;
	/** Ticks after dawn: mid-morning. */
	private static final long FIRST_HOUR = 1500;
	private static final long HOURS_SPREAD = 4000;
	/** At least this long between a place being ready and someone reaching it. */
	private static final long ROAD = 5000;

	/** Why nobody comes. Each has a sentence the player can read. */
	public enum Hindrance {
		NO_HEARTH, NO_BED, NO_FOOD, NOT_SAFE, FULL, UNHAPPY;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * @param freeBeds beds in sound homes that nobody has
	 * @param meals in storage across the realm
	 * @param guarded whether someone keeps watch, or a ward covers the hearth
	 * @param feeling how the people here find life
	 */
	public record Town(int population, int freeBeds, int meals, boolean guarded, Contentment.Level feeling) {
		public Town(int population, int freeBeds, int meals, boolean guarded) {
			this(population, freeBeds, meals, guarded, Contentment.Level.CONTENT);
		}
	}

	private Arrivals() {
	}

	public static List<Hindrance> hindrances(Realm realm, Town town, long now) {
		var hindrances = new ArrayList<Hindrance>();
		if (!realm.isLit()) {
			hindrances.add(Hindrance.NO_HEARTH);
		}
		if (town.population() >= LIMIT) {
			hindrances.add(Hindrance.FULL);
		} else if (town.freeBeds() == 0) {
			hindrances.add(Hindrance.NO_BED);
		}
		boolean open = realm.inForce(Decree.OPEN_GATES);
		if (town.meals() < town.population() * (open ? MEALS_EACH / 2 : MEALS_EACH)) {
			hindrances.add(Hindrance.NO_FOOD);
		}
		if (!open && !town.guarded() && now - realm.lastTrouble() < TROUBLE_LASTS) {
			hindrances.add(Hindrance.NOT_SAFE);
		}
		// Two or three unlucky people are not a town with a bad name.
		if (town.feeling() == Contentment.Level.MISERABLE && town.population() >= TALKED_ABOUT_FROM) {
			hindrances.add(Hindrance.UNHAPPY);
		}
		return hindrances;
	}

	/**
	 * Looks at the realm once and decides whether someone turns up now.
	 *
	 * @param dayTime ticks since the first dawn
	 * @param luck 0 to 1, settles the hour
	 */
	public static boolean isTime(Realm realm, Town town, long now, long dayTime, double luck) {
		if (!hindrances(realm, town, now).isEmpty()) {
			realm.expectNewcomer(null);
			return false;
		}
		@Nullable Long expected = realm.newcomerAt();
		if (expected == null) {
			// Word of an uneasy town makes people think it over for a day.
			long doubts = !realm.inForce(Decree.OPEN_GATES) && town.feeling() == Contentment.Level.UNEASY && town.population() >= TALKED_ABOUT_FROM ? DAY : 0;
			realm.expectNewcomer(now + untilMorning(dayTime, luck) + doubts);
			return false;
		}
		if (now < expected) {
			return false;
		}
		// Nobody arrives in the dark, however much later than planned this is.
		if (dayTime % DAY >= FIRST_HOUR + 2 * HOURS_SPREAD) {
			realm.expectNewcomer(now + untilMorning(dayTime, luck));
			return false;
		}
		realm.expectNewcomer(null);
		return true;
	}

	/** Ticks until some time next morning. */
	static long untilMorning(long dayTime, double luck) {
		long hour = FIRST_HOUR + (long) (luck * HOURS_SPREAD);
		long wait = Math.floorMod(hour - dayTime, DAY);
		return wait < ROAD ? wait + DAY : wait;
	}
}
