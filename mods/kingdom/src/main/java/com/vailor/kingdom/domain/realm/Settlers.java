package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Trait;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/** Makes up new people who are unlike those already here. */
public final class Settlers {
	/** Names to draw from, read from data. */
	public record Names(List<String> feminine, List<String> masculine, List<String> bynames) {
		public Names {
			feminine = List.copyOf(feminine);
			masculine = List.copyOf(masculine);
			bynames = List.copyOf(bynames);
		}
	}

	private static final int CANDIDATES = 12;
	private static final int PROVISIONS = 6;

	private final Names names;
	private final List<Trait> traits;
	private final List<String> voices;
	private final List<String> tastes;

	/** @throws IllegalArgumentException if there is too little to make a person from */
	public Settlers(Names names, Collection<Trait> traits, Collection<String> voices, Collection<String> tastes) {
		if (names.feminine().isEmpty() || names.masculine().isEmpty() || traits.isEmpty() || voices.isEmpty() || tastes.size() < 2) {
			throw new IllegalArgumentException("People need names, traits, voices and at least two tastes");
		}
		this.names = names;
		this.traits = List.copyOf(traits);
		this.voices = List.copyOf(voices);
		this.tastes = List.copyOf(tastes);
	}

	/** Of several people who might have come, the one least like anyone here. */
	public Subject create(RandomGenerator random, Collection<Subject> present, long now) {
		var candidates = new ArrayList<Subject>();
		for (int i = 0; i < CANDIDATES; i++) {
			candidates.add(candidate(random, present, now));
		}
		return candidates.stream().max(Comparator.comparingDouble(who -> distinctness(who, present))).orElseThrow();
	}

	private Subject candidate(RandomGenerator random, Collection<Subject> present, long now) {
		var style = random.nextBoolean() ? Looks.Style.FEMININE : Looks.Style.MASCULINE;
		var subject = new Subject(new UUID(random.nextLong(), random.nextLong()), name(random, style, present), Looks.random(random, style),
				personality(random), now);
		subject.pack(PROVISIONS);
		return subject;
	}

	/** Two people share a given name only once all are taken. */
	private PersonName name(RandomGenerator random, Looks.Style style, Collection<Subject> present) {
		Set<String> taken = present.stream().map(subject -> subject.name().given()).collect(Collectors.toSet());
		List<String> all = style == Looks.Style.FEMININE ? names.feminine() : names.masculine();
		List<String> free = all.stream().filter(name -> !taken.contains(name)).toList();
		return new PersonName(pick(random, free.isEmpty() ? all : free), names.bynames().isEmpty() ? "" : pick(random, names.bynames()));
	}

	private Personality personality(RandomGenerator random) {
		int wanted = random.nextInt(5) < 3 ? 2 : 3;
		var chosen = new ArrayList<Trait>();
		var left = new ArrayList<>(traits);
		while (chosen.size() < wanted && !left.isEmpty()) {
			Trait trait = left.remove(random.nextInt(left.size()));
			if (chosen.stream().noneMatch(trait::clashesWith)) {
				chosen.add(trait);
			}
		}
		String likes = pick(random, tastes);
		String dislikes = pick(random, tastes.stream().filter(taste -> !taste.equals(likes)).toList());
		return new Personality(chosen.stream().map(Trait::id).toList(), pick(random, voices), likes, dislikes, random.nextLong());
	}

	private static double distinctness(Subject who, Collection<Subject> present) {
		double least = Double.MAX_VALUE;
		for (Subject other : present) {
			long shared = who.personality().traits().stream().filter(other.personality()::has).count();
			least = Math.min(least, who.looks().differences(other.looks()) - 1.5 * shared);
		}
		return least;
	}

	private static <T> T pick(RandomGenerator random, List<T> from) {
		return from.get(random.nextInt(from.size()));
	}
}
