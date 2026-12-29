package com.vailor.machina.domain.drive;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * All parts that turn together, and what they do. It depends only on the parts, never on the order
 * they were built in: the calculation always starts at the lowest spot.
 *
 * <p>All speeds and strengths inside are those of that first part. Geared up, a part turns faster
 * but its load weighs more; geared down, the other way round. The slowest source sets the pace, so
 * adding a source never makes strength out of nothing.
 */
public final class Train {
	public static final double MAX_SPEED = 256;

	private final SortedMap<Spot, Ratio> ratios;
	private final Set<Spot> faults;
	private final DriveState state;
	private final double speed;
	private final double strength;
	private final double load;
	private double angle;
	private long since;

	private Train(SortedMap<Spot, Ratio> ratios, Set<Spot> faults, DriveState state, double speed, double strength, double load) {
		this.ratios = Collections.unmodifiableSortedMap(ratios);
		this.faults = Collections.unmodifiableSet(faults);
		this.state = state;
		this.speed = speed;
		this.strength = strength;
		this.load = load;
	}

	/** @param members every part joined to the first, and no other */
	static Train of(SortedMap<Spot, Part> members) {
		SortedMap<Spot, Ratio> ratios = new TreeMap<>();
		Set<Spot> locked = walk(members, ratios);

		double pace = Double.POSITIVE_INFINITY;
		double strength = 0;
		double load = 0;
		boolean forwards = false;
		boolean backwards = false;
		Set<Spot> sources = new TreeSet<>();
		for (Map.Entry<Spot, Part> member : members.entrySet()) {
			Ratio ratio = ratios.get(member.getKey());
			Part part = member.getValue();
			load += ratio.strengthAtStart(part.load());
			if (part.drive().isPresent()) {
				Drive drive = part.drive().get();
				double speed = ratio.undo(drive.speed());
				sources.add(member.getKey());
				forwards |= speed > 0;
				backwards |= speed < 0;
				pace = Math.min(pace, Math.abs(speed));
				strength += ratio.strengthAtStart(drive.strength());
			}
		}
		if (!locked.isEmpty()) {
			return new Train(ratios, locked, DriveState.LOCKED, 0, strength, load);
		}
		if (forwards && backwards) {
			return new Train(ratios, sources, DriveState.FIGHTING, 0, strength, load);
		}
		if (sources.isEmpty()) {
			return new Train(ratios, Set.of(), DriveState.STILL, 0, 0, load);
		}
		double speed = forwards ? pace : -pace;
		Set<Spot> tooFast = new TreeSet<>();
		ratios.forEach((spot, ratio) -> {
			if (Math.abs(ratio.applyTo(speed)) > MAX_SPEED) {
				tooFast.add(spot);
			}
		});
		if (!tooFast.isEmpty()) {
			return new Train(ratios, tooFast, DriveState.TOO_FAST, 0, strength, load);
		}
		if (load > strength) {
			return new Train(ratios, Set.of(), DriveState.STALLED, 0, strength, load);
		}
		return new Train(ratios, Set.of(), DriveState.TURNING, speed, strength, load);
	}

	/** Gives every member its ratio to the first, and returns the parts where two ways round disagree. */
	private static Set<Spot> walk(SortedMap<Spot, Part> members, SortedMap<Spot, Ratio> ratios) {
		Set<Spot> disagree = new TreeSet<>();
		Deque<Spot> open = new ArrayDeque<>();
		ratios.put(members.firstKey(), Ratio.SAME);
		open.add(members.firstKey());
		while (!open.isEmpty()) {
			Spot from = open.remove();
			Ratio ratio = ratios.get(from);
			Links.of(from, members::get, (to, link) -> {
				Ratio wanted = ratio.then(link);
				Ratio known = ratios.putIfAbsent(to, wanted);
				if (known == null) {
					open.add(to);
				} else if (!known.equals(wanted)) {
					disagree.add(from);
					disagree.add(to);
				}
			});
		}
		return disagree;
	}

	/** Sets where the train stands, so that {@code spot} is at {@code angle} at {@code time}. */
	void stand(Spot spot, double angle, long time) {
		this.angle = ratios.get(spot).undo(angle);
		this.since = time;
	}

	public Set<Spot> members() {
		return ratios.keySet();
	}

	public Set<Spot> faults() {
		return faults;
	}

	public DriveState state() {
		return state;
	}

	public double speedAt(Spot spot) {
		return ratios.get(spot).applyTo(speed);
	}

	/** Strength of all sources, as felt at this part. */
	public double strengthAt(Spot spot) {
		return ratios.get(spot).strengthHere(strength);
	}

	/** Load of all machines, as felt at this part. */
	public double loadAt(Spot spot) {
		return ratios.get(spot).strengthHere(load);
	}

	public Motion motionAt(Spot spot) {
		return new Motion(state, speedAt(spot), ratios.get(spot).applyTo(angle), since, faults.contains(spot));
	}
}
