package com.vailor.arcana.application;

import com.vailor.arcana.domain.ritual.Attunement;
import com.vailor.arcana.domain.ritual.Offset;
import com.vailor.arcana.domain.ritual.Ritual;
import com.vailor.arcana.domain.ritual.RitualReading;
import com.vailor.arcana.domain.ritual.RitualSite;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/** The use case behind touching an altar. Every check passes before the first offering is taken. */
public final class PerformRitual {
	/** The altar's surroundings, plus the one way to change them. */
	public interface Altar extends RitualSite {
		void consumeOfferings(Set<Offset> pedestals);
	}

	public interface Performer {
		Attunement attunement();

		void attune(Attunement grown);
	}

	/** What each ritual does. {@code R} is a reason the player can be shown. */
	public interface Effects<R> {
		/** A reason the ritual would be wasted right now, or empty if it can go ahead. */
		Optional<R> obstacle(Ritual ritual);

		void apply(Ritual ritual);
	}

	public sealed interface Outcome<R> {
		record Completed<R>(Ritual ritual, Attunement before, Attunement after) implements Outcome<R> {
		}

		record Incomplete<R>(RitualReading reading) implements Outcome<R> {
		}

		record Obstructed<R>(Ritual ritual, R reason) implements Outcome<R> {
		}

		record NothingKnown<R>() implements Outcome<R> {
		}
	}

	private PerformRitual() {
	}

	public static <R> Outcome<R> at(Altar altar, Performer performer, Collection<Ritual> rituals, Effects<R> effects) {
		Attunement before = performer.attunement();
		Optional<RitualReading> best = RitualReading.best(rituals, altar, before);
		if (best.isEmpty()) {
			return new Outcome.NothingKnown<>();
		}
		RitualReading reading = best.get();
		if (!reading.ready()) {
			return new Outcome.Incomplete<>(reading);
		}
		Ritual ritual = reading.ritual();
		Optional<R> obstacle = effects.obstacle(ritual);
		if (obstacle.isPresent()) {
			return new Outcome.Obstructed<>(ritual, obstacle.get());
		}
		altar.consumeOfferings(reading.usedPedestals());
		effects.apply(ritual);
		Attunement after = before.afterCompleting(ritual.tier());
		performer.attune(after);
		return new Outcome.Completed<>(ritual, before, after);
	}
}
