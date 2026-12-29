package com.vailor.kingdom.domain.mind;

import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Temper;
import org.jspecify.annotations.Nullable;

/** When someone sleeps and works, as hours of the day from 0 to 24. Depends on their post and their traits. */
public record Hours(double sleepFrom, double sleepUntil, double workFrom, double workUntil) {
	private static final double BEDTIME = 21;
	private static final double DAWN = 6;

	public static Hours of(@Nullable Post post, Temper temper) {
		double bed = post == null ? BEDTIME : post.sleep();
		double wake = post == null ? DAWN : post.wake();
		double from = post == null ? DAWN : post.from();
		double until = post == null ? DAWN : post.until();
		return new Hours(wrap(bed + temper.retire()), wrap(wake + temper.rise()), wrap(from + temper.rise()), wrap(until + temper.retire() / 2));
	}

	public boolean isBedtime(double hour) {
		return isBetween(hour, sleepFrom, sleepUntil);
	}

	public boolean isWorktime(double hour) {
		return isBetween(hour, workFrom, workUntil);
	}

	/** Whether an hour falls in a span that may run past midnight. */
	public static boolean isBetween(double hour, double from, double until) {
		return from <= until ? hour >= from && hour < until : hour >= from || hour < until;
	}

	private static double wrap(double hour) {
		return ((hour % 24) + 24) % 24;
	}

	/** @param dayTime ticks since dawn, the way the game counts them */
	public static double ofDayTime(long dayTime) {
		return wrap(dayTime / 1000.0 + DAWN);
	}
}
