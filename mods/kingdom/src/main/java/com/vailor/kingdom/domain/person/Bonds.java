package com.vailor.kingdom.domain.person;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** How a person feels about everyone they have met. */
public final class Bonds {
	private static final int MOST = 60;

	/** No quarrel makes anyone hate a neighbour for good. */
	private static final double COLDEST = -0.5;
	/** Ticks until half of what they hold against someone is forgiven. */
	private static final double FORGIVES_HALF_IN = 3 * 24000;

	private final Map<UUID, Bond> bonds = new LinkedHashMap<>();
	/** What has added up to it, by deed. Good deeds count upwards and bad ones downwards. */
	private final Map<UUID, Map<Deed, Double>> because = new HashMap<>();

	public Bonds() {
	}

	public Bonds(Map<UUID, Bond> saved) {
		bonds.putAll(saved);
	}

	public Bonds(Map<UUID, Bond> saved, Map<UUID, Map<Deed, Double>> savedReasons) {
		this(saved);
		savedReasons.forEach((who, reasons) -> {
			if (bonds.containsKey(who) && !reasons.isEmpty()) {
				because.put(who, new EnumMap<>(reasons));
			}
		});
	}

	/**
	 * Something passed between them and another person of the realm.
	 *
	 * @param much 1 for the usual
	 * @return whether it made a friend of someone who was none
	 */
	public boolean happened(UUID other, Deed deed, double much, Temper temper) {
		Bond before = with(other);
		double warmer = deed.warmer() * much;
		met(other, warmer > 0 ? warmer : 0, temper);
		if (warmer < 0) {
			// Being good company does not make anyone more easily hurt, but holding on to things does.
			Bond now = with(other);
			double worse = now.changed(warmer * Math.clamp(temper.grudge(), 0.4, 1.6), 0).warmth();
			bonds.put(other, new Bond(Math.max(worse, Math.min(COLDEST, now.warmth())), now.familiarity()));
		}
		remember(other, deed, warmer);
		return !before.isFriend() && with(other).isFriend();
	}

	/** Notes what a change that was made otherwise came of. */
	public void remember(UUID other, Deed deed, double warmer) {
		if (bonds.containsKey(other) && warmer != 0) {
			because.computeIfAbsent(other, who -> new EnumMap<>(Deed.class)).merge(deed, warmer, Double::sum);
		}
	}

	/** What did most to make them feel as they do. Nothing for someone they do not care about either way. */
	public Optional<Deed> why(UUID other) {
		double warmth = with(other).warmth();
		if (Math.abs(warmth) < 0.1) {
			return Optional.empty();
		}
		return because.getOrDefault(other, Map.of()).entrySet().stream().filter(reason -> reason.getValue() * warmth > 0)
				.max(Comparator.comparingDouble(reason -> Math.abs(reason.getValue()))).map(Map.Entry::getKey);
	}

	public Map<Deed, Double> reasons(UUID other) {
		return Map.copyOf(because.getOrDefault(other, Map.of()));
	}

	/** Time heals what people hold against each other. It takes nothing away from a friendship. */
	public void forgive(double ticks, Temper temper) {
		because.forEach((other, reasons) -> {
			double left = Math.pow(0.5, ticks / (FORGIVES_HALF_IN * temper.grudge()));
			reasons.replaceAll((deed, weight) -> weight < 0 ? weight * left : weight);
			Bond now = with(other);
			if (now.warmth() < 0) {
				bonds.put(other, new Bond(now.warmth() * left, now.familiarity()));
			}
		});
	}

	public Bond with(UUID other) {
		return bonds.getOrDefault(other, Bond.STRANGER);
	}

	/** @param warmer how much better they feel about them; negative for worse */
	public void met(UUID other, double warmer, Temper temper) {
		bonds.put(other, with(other).changed(warmer * temper.warmth(), 0.12));
		if (bonds.size() > MOST) {
			bonds.entrySet().stream().min(Map.Entry.comparingByValue((a, b) -> Double.compare(weight(a), weight(b))))
					.ifPresent(least -> {
						because.remove(least.getKey());
						bonds.remove(least.getKey());
					});
		}
	}

	private static double weight(Bond bond) {
		return Math.abs(bond.warmth()) + bond.familiarity();
	}

	public Map<UUID, Bond> all() {
		return Map.copyOf(bonds);
	}
}
