package com.vailor.machina.domain.drive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/**
 * Every part of one world that is present, sorted into trains. Changes are only noted; the next
 * {@link #settle} works out the trains they touch and leaves all others alone.
 */
public final class Drivetrain {
	private final Map<Spot, Part> parts = new HashMap<>();
	private final Map<Spot, Train> trains = new HashMap<>();
	private final Set<Spot> disturbed = new HashSet<>();

	/** Adds a part or changes the one there. Saying the same again costs nothing. */
	public void put(Spot spot, Part part) {
		if (!part.equals(parts.put(spot, part))) {
			disturbed.add(spot);
		}
	}

	public void remove(Spot spot) {
		if (parts.remove(spot) != null) {
			disturbed.add(spot);
		}
	}

	public @Nullable Part part(Spot spot) {
		return parts.get(spot);
	}

	/** The train a part belongs to since the last {@link #settle}. */
	public @Nullable Train train(Spot spot) {
		return trains.get(spot);
	}

	/**
	 * Works out every train that changed.
	 *
	 * @param now the time from which the result holds
	 * @return the changed trains, empty if nothing did
	 */
	public Collection<Train> settle(long now) {
		if (disturbed.isEmpty()) {
			return List.of();
		}
		SortedSet<Spot> open = new TreeSet<>();
		for (Spot spot : disturbed) {
			open.add(spot);
			Train before = trains.get(spot);
			if (before != null) {
				open.addAll(before.members());
			}
		}
		disturbed.clear();

		List<Train> changed = new ArrayList<>();
		Set<Spot> done = new HashSet<>();
		for (Spot start : open) {
			if (!parts.containsKey(start)) {
				trains.remove(start);
			} else if (!done.contains(start)) {
				SortedMap<Spot, Part> members = joinedTo(start);
				done.addAll(members.keySet());
				Train train = Train.of(members);
				keepAngle(train, now);
				for (Spot spot : members.keySet()) {
					trains.put(spot, train);
				}
				changed.add(train);
			}
		}
		return changed;
	}

	private SortedMap<Spot, Part> joinedTo(Spot start) {
		SortedMap<Spot, Part> members = new TreeMap<>();
		Deque<Spot> open = new ArrayDeque<>();
		members.put(start, parts.get(start));
		open.add(start);
		while (!open.isEmpty()) {
			Links.of(open.remove(), parts::get, (to, ratio) -> {
				if (members.putIfAbsent(to, parts.get(to)) == null) {
					open.add(to);
				}
			});
		}
		return members;
	}

	/** Lets the new train stand as the biggest train it was made from stood, so most parts do not jump. */
	private void keepAngle(Train train, long now) {
		Spot like = train.members().iterator().next();
		Train biggest = null;
		for (Spot spot : train.members()) {
			Train old = trains.get(spot);
			if (old != null && (biggest == null || old.members().size() > biggest.members().size())) {
				biggest = old;
				like = spot;
			}
		}
		train.stand(like, biggest == null ? 0 : biggest.motionAt(like).angleAt(now), now);
	}
}
