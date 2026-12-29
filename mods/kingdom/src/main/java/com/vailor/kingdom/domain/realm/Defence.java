package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

/** The patrol routes of a realm, and its alarm. */
public final class Defence {
	public static final int ROUTES = 4;

	/** A patrol post. Routes are walked in the order their posts were put up. */
	public record Stop(int route, Spot spot) {
	}

	private final List<Stop> stops = new ArrayList<>();
	/** The one that is on, or the last there was. */
	private @Nullable Alarm alarm;

	public Defence() {
	}

	public Defence(List<Stop> stops, @Nullable Alarm alarm) {
		this.stops.addAll(stops);
		this.alarm = alarm;
	}

	public List<Stop> stops() {
		return List.copyOf(stops);
	}

	public List<Spot> route(int number) {
		return stops.stream().filter(stop -> stop.route() == number).map(Stop::spot).toList();
	}

	/** The route a post belongs to, or 0. */
	public int routeAt(Spot spot) {
		return stops.stream().filter(stop -> stop.spot().equals(spot)).mapToInt(Stop::route).findFirst().orElse(0);
	}

	/** Puts a post at the end of a route, taking it out of any other. */
	public void put(Spot spot, int route) {
		remove(spot);
		stops.add(new Stop(Math.clamp(route, 1, ROUTES), spot));
	}

	public boolean remove(Spot spot) {
		return stops.removeIf(stop -> stop.spot().equals(spot));
	}

	/** Where a new post goes when nobody says. */
	public int latestRoute() {
		return stops.isEmpty() ? 1 : stops.getLast().route();
	}

	public @Nullable Alarm alarm() {
		return alarm;
	}

	public boolean isAlarmed() {
		return alarm != null && alarm.isOn();
	}

	public void raise(Alarm rung) {
		alarm = rung;
	}

	/** Notes something about the alarm that is on. Without one nothing is noted. */
	public void note(UnaryOperator<Alarm> change) {
		if (isAlarmed()) {
			alarm = change.apply(alarm);
		}
	}
}
