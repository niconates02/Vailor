package com.vailor.kingdom.domain.mind;

import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.work.Snag;
import java.util.EnumSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Everything someone takes into account when choosing what to do: themselves, their surroundings and
 * the time. The same situation always leads to the same choice.
 *
 * @param seed their own small preferences
 * @param hour of the day, 0 to 24
 * @param post the work they hold, if any, and {@code workplaceSound} whether it can be done there
 * @param skill at that post, 0 to 1
 * @param food whether they know of anything to eat
 * @param health 0 to 1
 * @param company how many people nearby could be talked to, {@code liking} how much they like the best of them
 * @param allies people nearby who would stand with them in a fight
 * @param friendInDanger whether someone they are fond of is being chased or fought near them
 * @param hurtNearby distance to someone lying hurt, or infinity
 * @param rulerDistance infinity when the ruler is not around
 * @param onLand whether they are inside the realm
 * @param spirits how they find life here, from -1 to 1
 * @param feast whether one is on
 * @param curfew whether people are to be indoors early, and {@code commonTable} whether they are to eat together
 * @param alarm whether the bell was rung and nobody has called it over, and {@code leads} whether that is theirs to do
 * @param aloft whether they are up on a tower, out of reach
 * @param snag what stopped them the last time they tried to work
 * @param blocked things they just tried and could not do
 */
public record Situation(Temper temper, long seed, Needs needs, double hour, boolean raining, @Nullable Post post, boolean workplaceSound,
		double skill, boolean home, boolean food, @Nullable Threat threat, double health, int company, double liking, int allies,
		boolean friendInDanger, double hurtNearby, Orders orders, double rulerDistance, boolean onLand, double grief, double spirits, boolean feast, boolean curfew, boolean commonTable, boolean alarm, boolean leads,
		boolean aloft, @Nullable Snag snag, Set<Activity> blocked) {
	private static final double NEAR = 10;

	public Hours hours() {
		return Hours.of(post, temper);
	}

	public boolean isNight() {
		return Hours.isBetween(hour, 19, 5.5);
	}

	/** The hours at which everyone is to eat together, if the ruler wants that. */
	public boolean isMealtime() {
		return commonTable && (Hours.isBetween(hour, 12, 13) || Hours.isBetween(hour, 17.5, 18.5));
	}

	/** From early evening until dawn, if the ruler wants that. */
	boolean isPastCurfew() {
		return curfew && Hours.isBetween(hour, 18.5, 5);
	}

	Set<When> circumstances() {
		var circumstances = EnumSet.of(When.ALWAYS, isNight() ? When.NIGHT : When.DAY);
		add(circumstances, When.RAIN, raining);
		add(circumstances, When.ALONE, company == 0);
		add(circumstances, When.CROWD, company >= 3);
		add(circumstances, When.GRIEVING, grief > 0.3);
		add(circumstances, When.HUNGRY, needs.food() < 0.4);
		add(circumstances, When.TIRED, needs.rest() < 0.35);
		add(circumstances, When.RULER_NEAR, rulerDistance < NEAR);
		add(circumstances, When.NO_POST, post == null);
		return circumstances;
	}

	private static void add(Set<When> circumstances, When when, boolean holds) {
		if (holds) {
			circumstances.add(when);
		}
	}

	/** A situation that starts out calm and ordinary, to be changed one thing at a time. */
	public static Builder at(double hour) {
		return new Builder(hour);
	}

	public static final class Builder {
		private final double hour;
		private Temper temper = Temper.ORDINARY;
		private long seed;
		private Needs needs = new Needs(0.8, 0.8, 0.8, 1, 0.8);
		private boolean raining;
		private @Nullable Post post;
		private boolean workplaceSound = true;
		private double skill;
		private boolean home = true;
		private boolean food = true;
		private @Nullable Threat threat;
		private double health = 1;
		private int company;
		private double liking;
		private int allies;
		private boolean friendInDanger;
		private double hurtNearby = Double.POSITIVE_INFINITY;
		private Orders orders = Orders.NONE;
		private double rulerDistance = Double.POSITIVE_INFINITY;
		private boolean onLand = true;
		private double grief;
		private double spirits;
		private boolean feast;
		private boolean curfew;
		private boolean commonTable;
		private boolean alarm;
		private boolean leads;
		private boolean aloft;
		private @Nullable Snag snag;
		private Set<Activity> blocked = Set.of();

		private Builder(double hour) {
			this.hour = hour;
		}

		public Builder person(Temper who, long theirSeed) {
			temper = who;
			seed = theirSeed;
			return this;
		}

		public Builder needs(Needs value) {
			needs = value;
			return this;
		}

		public Builder raining(boolean value) {
			raining = value;
			return this;
		}

		public Builder post(@Nullable Post value, boolean sound, double skillAtIt) {
			post = value;
			workplaceSound = sound;
			skill = skillAtIt;
			return this;
		}

		public Builder home(boolean value) {
			home = value;
			return this;
		}

		public Builder food(boolean value) {
			food = value;
			return this;
		}

		public Builder threat(@Nullable Threat value) {
			threat = value;
			return this;
		}

		public Builder health(double value) {
			health = value;
			return this;
		}

		public Builder company(int people, double likingTheBest) {
			company = people;
			liking = likingTheBest;
			return this;
		}

		public Builder allies(int value) {
			allies = value;
			return this;
		}

		public Builder friendInDanger(boolean value) {
			friendInDanger = value;
			return this;
		}

		public Builder hurtNearby(double distance) {
			hurtNearby = distance;
			return this;
		}

		public Builder orders(Orders value, double distanceToRuler) {
			orders = value;
			rulerDistance = distanceToRuler;
			return this;
		}

		public Builder onLand(boolean value) {
			onLand = value;
			return this;
		}

		public Builder grief(double value) {
			grief = value;
			return this;
		}

		public Builder spirits(double value) {
			spirits = value;
			return this;
		}

		public Builder feast(boolean on) {
			feast = on;
			return this;
		}

		public Builder decrees(boolean earlyCurfew, boolean sharedMeals) {
			curfew = earlyCurfew;
			commonTable = sharedMeals;
			return this;
		}

		public Builder alarm(boolean rung, boolean theirsToEnd) {
			alarm = rung;
			leads = theirsToEnd;
			return this;
		}

		public Builder aloft(boolean value) {
			aloft = value;
			return this;
		}

		public Builder snag(@Nullable Snag value) {
			snag = value;
			return this;
		}

		public Builder blocked(Set<Activity> value) {
			blocked = value;
			return this;
		}

		public Situation build() {
			return new Situation(temper, seed, needs, hour, raining, post, workplaceSound, skill, home, food, threat, health, company, liking,
					allies, friendInDanger, hurtNearby, orders, rulerDistance, onLand, grief, spirits, feast, curfew, commonTable, alarm, leads, aloft, snag,
					blocked.isEmpty() ? Set.of() : EnumSet.copyOf(blocked));
		}
	}
}
