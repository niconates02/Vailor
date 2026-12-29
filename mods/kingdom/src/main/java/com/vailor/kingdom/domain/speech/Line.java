package com.vailor.kingdom.domain.speech;

import com.vailor.kingdom.domain.realm.Lore;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Something that can be said, read from data.
 *
 * @param id names it for translators
 * @param text English, with {@code {slots}} for names and places
 * @param when facts that must all hold. One starting with {@code !} must not.
 */
public record Line(String id, String text, List<String> when) {
	private static final Pattern SLOT = Pattern.compile("\\{(\\w+)}");

	public Line {
		when = List.copyOf(when);
	}

	public boolean isTrue(Facts facts) {
		for (String condition : when) {
			if (condition.startsWith("!") ? facts.holds(condition.substring(1)) : !facts.holds(condition)) {
				return false;
			}
		}
		return slots().stream().allMatch(facts.words()::containsKey);
	}

	/** The traits and tastes that saying it gives away, in the form {@link Lore} keeps them. */
	public List<String> reveals() {
		return when.stream().map(condition -> condition.startsWith("likes.") ? Lore.LIKES : condition.startsWith("dislikes.") ? Lore.DISLIKES
				: condition).filter(fact -> fact.equals(Lore.LIKES) || fact.equals(Lore.DISLIKES) || fact.startsWith(Lore.TRAIT)).toList();
	}

	/** The slots in the order they are filled. */
	public List<String> slots() {
		return SLOT.matcher(text).results().map(match -> match.group(1)).toList();
	}

	/** The text the way the game's translations want it, with numbered places for the slots. */
	public String template() {
		int[] at = {0};
		return SLOT.matcher(text.replace("%", "%%")).replaceAll(match -> Matcher.quoteReplacement("%" + ++at[0] + "$s"));
	}

	public String said(Facts facts) {
		return SLOT.matcher(text).replaceAll(match -> Matcher.quoteReplacement(facts.words().getOrDefault(match.group(1), "?")));
	}
}
