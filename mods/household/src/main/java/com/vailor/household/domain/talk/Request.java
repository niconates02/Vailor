package com.vailor.household.domain.talk;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Something said to an elf in the chat, by its name: "Hob, fetch me 10 torches".
 *
 * @param count how many to fetch
 * @param what the thing to fetch, in small letters
 */
public record Request(Kind kind, int count, String what) {
	public enum Kind { FOLLOW, WAIT, WORK, PICK_UP, LEAVE_BE, FETCH }

	private static final int A_LOT = 64;
	private static final Pattern FETCH = Pattern.compile("(?:please )?(?:fetch|bring|get)(?: me)?(?: (\\d{1,4}|an?|some|the))? ([\\p{L} '\\-]+)");
	private static final List<String> EVERYBODY = List.of("elf", "elves");

	/** @return nothing, if it was not said to somebody of that name, or makes no sense */
	public static Optional<Request> read(String said, String name) {
		String text = said.toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "").strip();
		String rest = null;
		for (String called : List.of(name.toLowerCase(Locale.ROOT), EVERYBODY.get(0), EVERYBODY.get(1))) {
			if (text.startsWith(called) && text.length() > called.length() && !Character.isLetter(text.charAt(called.length()))) {
				rest = text.substring(called.length()).replaceFirst("^[,: ]+", "");
				break;
			}
		}
		if (rest == null) {
			return Optional.empty();
		}
		return switch (rest) {
			case "come", "come along", "come here", "follow", "follow me" -> plain(Kind.FOLLOW);
			case "wait", "wait here", "stay", "stay here" -> plain(Kind.WAIT);
			case "go home", "home", "go to work", "back to work", "work" -> plain(Kind.WORK);
			case "pick up", "pick that up", "pick this up", "pick it up" -> plain(Kind.PICK_UP);
			case "leave it", "leave that", "leave it be" -> plain(Kind.LEAVE_BE);
			default -> fetch(rest);
		};
	}

	private static Optional<Request> plain(Kind kind) {
		return Optional.of(new Request(kind, 0, ""));
	}

	private static Optional<Request> fetch(String rest) {
		Matcher words = FETCH.matcher(rest);
		if (!words.matches()) {
			return Optional.empty();
		}
		String many = words.group(1);
		int count = many == null || many.equals("some") || many.equals("the") ? A_LOT : many.startsWith("a") ? 1 : Math.clamp(Integer.parseInt(many), 1, A_LOT);
		return Optional.of(new Request(Kind.FETCH, count, words.group(2).strip()));
	}

	/** How well a thing's name answers to what was asked: 0 not at all, and 3 to the letter. */
	public int fits(String thing) {
		String name = thing.toLowerCase(Locale.ROOT);
		if (name.equals(what)) {
			return 3;
		}
		String asked = singular(what);
		if (singular(name).equals(asked)) {
			return 2;
		}
		return (" " + singular(name) + " ").contains(" " + asked + " ") ? 1 : 0;
	}

	private static String singular(String name) {
		if (name.endsWith("ches") || name.endsWith("shes") || name.endsWith("oes") || name.endsWith("xes")) {
			return name.substring(0, name.length() - 2);
		}
		return name.endsWith("s") && !name.endsWith("ss") ? name.substring(0, name.length() - 1) : name;
	}
}
