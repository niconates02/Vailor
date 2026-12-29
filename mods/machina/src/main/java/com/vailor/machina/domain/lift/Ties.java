package com.vailor.machina.domain.lift;

import com.vailor.machina.domain.drive.Spot;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.TreeMap;

/**
 * Which blocks somebody has tied together to be lifted as one, whatever they are made of. Every
 * bundle hangs together and is small enough for a rope, and no block is in two of them.
 *
 * @param <K> a kind of block
 */
public final class Ties<K> {
	public enum Result {
		TIED,
		TOO_MUCH,
		/** Some of it touches none of the rest. */
		APART
	}

	private final Map<Spot, TreeMap<Spot, K>> bundles = new HashMap<>();

	/** Ties these blocks to each other and to every bundle they are already in, or changes nothing. */
	public Result tie(Map<Spot, K> blocks) {
		TreeMap<Spot, K> all = new TreeMap<>();
		for (Spot spot : blocks.keySet()) {
			all.putAll(at(spot));
		}
		all.putAll(blocks);
		if (all.isEmpty()) {
			return Result.APART;
		}
		if (all.size() > Haul.MOST) {
			return Result.TOO_MUCH;
		}
		if (Haul.grab(all.firstKey(), all::containsKey).orElseThrow().size() < all.size()) {
			return Result.APART;
		}
		keep(all);
		return Result.TIED;
	}

	private void keep(TreeMap<Spot, K> bundle) {
		bundle.keySet().forEach(spot -> bundles.put(spot, bundle));
	}

	/** The whole bundle this place is in, empty if it is in none. */
	public SequencedMap<Spot, K> at(Spot spot) {
		TreeMap<Spot, K> bundle = bundles.get(spot);
		return bundle == null ? new TreeMap<>() : new TreeMap<>(bundle);
	}

	public boolean holds(Spot spot) {
		return bundles.containsKey(spot);
	}

	/** Unties the whole bundle. */
	public boolean untie(Spot spot) {
		Collection<Spot> gone = at(spot).keySet();
		gone.forEach(bundles::remove);
		return !gone.isEmpty();
	}

	/** Forgets one block. What still hangs together stays tied. */
	public void drop(Spot spot) {
		SequencedMap<Spot, K> rest = at(spot);
		untie(spot);
		rest.remove(spot);
		while (!rest.isEmpty()) {
			TreeMap<Spot, K> piece = new TreeMap<>();
			for (Spot joined : Haul.grab(rest.firstEntry().getKey(), rest::containsKey).orElseThrow()) {
				piece.put(joined, rest.remove(joined));
			}
			keep(piece);
		}
	}

	/** The bundle went up or down by one. Whatever was tied where it is now cannot be there any more. */
	public void move(Spot member, boolean up) {
		SequencedMap<Spot, K> before = at(member);
		untie(member);
		TreeMap<Spot, K> after = new TreeMap<>();
		before.forEach((spot, kind) -> after.put(new Spot(spot.x(), spot.y() + (up ? 1 : -1), spot.z()), kind));
		after.keySet().forEach(this::drop);
		keep(after);
	}

	/** Every bundle once. */
	public List<Map<Spot, K>> all() {
		return bundles.entrySet().stream().filter(e -> e.getValue().firstKey().equals(e.getKey()))
				.sorted(Map.Entry.comparingByKey()).<Map<Spot, K>>map(e -> new TreeMap<>(e.getValue())).toList();
	}
}
