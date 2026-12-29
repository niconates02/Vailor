package com.vailor.kingdom.domain.realm;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The feast that is on, if one is, and when the last was. Everyone eats once, and it is only worth something to those who did. */
public final class Feasts {
	/** What there is to do, in this order. */
	public enum Stage {
		GATHER(700), EAT(1000), DANCE(1100), TELL(1100);

		private final int ticks;

		Stage(int ticks) {
			this.ticks = ticks;
		}
	}

	/** Why none can be called. Each has a sentence the player can read. */
	public enum Refusal {
		NO_HEARTH, ALREADY, ALARM, TOO_FEW, TOO_SOON, NOT_NOW, NO_FOOD;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final int LASTS = 3900;
	/** Often enough to look forward to, too seldom to live on. */
	public static final long APART = 4 * 24000;
	private static final int COMPANY = 3;
	/** There must be enough left for the day after. */
	private static final int MEALS_EACH = 2;
	private static final double FROM = 10, UNTIL = 20;

	private @Nullable Long calledAt;
	private boolean on;
	private final Set<UUID> ate = new LinkedHashSet<>();

	public Feasts() {
	}

	public Feasts(@Nullable Long calledAt, boolean on, Collection<UUID> ate) {
		this.calledAt = calledAt;
		this.on = on;
		this.ate.addAll(ate);
	}

	public @Nullable Long calledAt() {
		return calledAt;
	}

	/** Until {@link #end}, even when its time is up. */
	public boolean isOn() {
		return on;
	}

	public Set<UUID> ate() {
		return Collections.unmodifiableSet(ate);
	}

	public static Optional<Refusal> refusal(Realm realm, int meals, double hour, long now) {
		Feasts feasts = realm.feasts();
		if (!realm.isLit()) {
			return Optional.of(Refusal.NO_HEARTH);
		}
		if (feasts.on) {
			return Optional.of(Refusal.ALREADY);
		}
		if (realm.defence().isAlarmed()) {
			return Optional.of(Refusal.ALARM);
		}
		if (realm.population() < COMPANY) {
			return Optional.of(Refusal.TOO_FEW);
		}
		if (feasts.calledAt != null && now - feasts.calledAt < APART) {
			return Optional.of(Refusal.TOO_SOON);
		}
		if (hour < FROM || hour >= UNTIL) {
			return Optional.of(Refusal.NOT_NOW);
		}
		return meals < MEALS_EACH * realm.population() ? Optional.of(Refusal.NO_FOOD) : Optional.empty();
	}

	public void call(long now) {
		calledAt = now;
		on = true;
		ate.clear();
	}

	/** Nothing when no feast is on, or its time is up. */
	public @Nullable Stage stage(long now) {
		long left = elapsed(now);
		if (!on || left < 0) {
			return null;
		}
		for (Stage stage : Stage.values()) {
			if (left < stage.ticks) {
				return stage;
			}
			left -= stage.ticks;
		}
		return null;
	}

	/** Ticks since this part of it began. */
	public int into(long now) {
		long left = elapsed(now);
		for (Stage stage : Stage.values()) {
			if (left < stage.ticks) {
				break;
			}
			left -= stage.ticks;
		}
		return (int) left;
	}

	private long elapsed(long now) {
		return calledAt == null ? -1 : now - calledAt;
	}

	public boolean hasEaten(UUID who) {
		return ate.contains(who);
	}

	/** @return false if they have had their share */
	public boolean eats(UUID who) {
		return on && ate.add(who);
	}

	/** @return who ate, for remembering it */
	public Set<UUID> end() {
		on = false;
		Set<UUID> guests = Set.copyOf(ate);
		ate.clear();
		return guests;
	}
}
