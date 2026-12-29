package com.vailor.kingdom.domain.speech;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** Finds something true to say. The more a line has to do with the moment, the likelier it is to be chosen. */
public final class Phrasebook {
	private final List<Line> lines;

	public Phrasebook(Collection<Line> lines) {
		this.lines = List.copyOf(lines);
	}

	public List<Line> lines() {
		return lines;
	}

	/**
	 * @param occasion the fact that must be among a line's conditions, such as {@code greeting}
	 * @param recent ids of lines not to repeat, unless there is nothing else
	 */
	public Optional<Line> choose(String occasion, Facts facts, Collection<String> recent, RandomGenerator random) {
		facts.add(occasion);
		List<Line> fitting = lines.stream().filter(line -> line.when().contains(occasion) && line.isTrue(facts)).toList();
		List<Line> fresh = fitting.stream().filter(line -> !recent.contains(line.id())).toList();
		List<Line> from = fresh.isEmpty() ? fitting : fresh;
		double total = from.stream().mapToDouble(Phrasebook::weight).sum();
		double at = random.nextDouble() * total;
		for (Line line : from) {
			at -= weight(line);
			if (at < 0) {
				return Optional.of(line);
			}
		}
		return from.isEmpty() ? Optional.empty() : Optional.of(from.getLast());
	}

	private static double weight(Line line) {
		return Math.pow(2, line.when().size() - 1);
	}
}
