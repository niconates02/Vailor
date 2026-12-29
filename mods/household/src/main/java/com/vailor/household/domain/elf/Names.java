package com.vailor.household.domain.elf;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Elves call themselves after things found about a house and a hedge. */
public final class Names {
	static final List<String> ALL = List.of("Thimble", "Crumb", "Burdock", "Tansy", "Ladle", "Nettlewick", "Bodkin", "Sorrel", "Trivet", "Marrow", "Hob", "Teasel",
			"Skillet", "Fennick", "Barleymow", "Cobweb", "Pipkin", "Wattle", "Dumpling", "Mugwort", "Spindle", "Tuppence", "Bracken", "Gimlet", "Oatie", "Hazelnut",
			"Bellows", "Moth", "Turnip", "Yarrow", "Cinder", "Pocket", "Suet", "Damson", "Tallow", "Brindle", "Candlewick", "Fidget", "Parsnip", "Mossop",
			"Treacle", "Button", "Hassock", "Clover", "Pestle", "Rushlight", "Snippet", "Medlar", "Doily", "Quill");

	/** Not every two halves make a name one would want. */
	private static final Set<String> UNKIND = Set.of("Dumb", "Numb", "Bumb", "Nob", "Snob", "Sob", "Midget");
	private static final Pattern HALVES = Pattern.compile("(Qu|[^aeiouyAEIOUY]+)(\\p{L}{2,})");

	private Names() {
	}

	/** It begins like the one and ends like the other: the child of Tansy and Hob is called Tob, or Hansy. */
	public static String childOf(String one, String other, RandomGenerator dice, Collection<String> taken) {
		List<String> both = Stream.of(joined(one, other), joined(other, one)).filter(name -> !name.isEmpty() && !taken.contains(name) && !UNKIND.contains(name)).distinct().toList();
		return both.isEmpty() ? any(dice, taken) : both.get(dice.nextInt(both.size()));
	}

	private static String joined(String one, String other) {
		Matcher head = HALVES.matcher(one), tail = HALVES.matcher(other);
		if (!head.matches() || !tail.matches()) {
			return "";
		}
		String name = head.group(1) + tail.group(2).toLowerCase(Locale.ROOT);
		return Character.toUpperCase(name.charAt(0)) + name.substring(1);
	}

	/** One that nobody near has, if there is any left. */
	public static String any(RandomGenerator dice, Collection<String> taken) {
		List<String> free = ALL.stream().filter(name -> !taken.contains(name)).toList();
		List<String> from = free.isEmpty() ? ALL : free;
		return from.get(dice.nextInt(from.size()));
	}
}
