package com.vailor.guide.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the few marks that words in the language file may carry: {@code *bold*}, {@code [words](chapter/page)} for a
 * link, and {@code @mod_id } at the start of a line that is only there together with that mod.
 */
public final class Words {
	private static final Pattern MARK = Pattern.compile("\\*([^*]+)\\*|\\[([^\\]]+)]\\(([a-z0-9_/]+)\\)");
	private static final Pattern ONLY_WITH = Pattern.compile("@([a-z0-9_]+) (.*)");

	/** @param link address in the book, or empty */
	public record Span(String text, boolean bold, String link) {
	}

	private Words() {
	}

	/** @param present whether a mod is there; @param leads whether an address is in the book. A link to nowhere becomes plain words. */
	public static List<Span> read(String text, Predicate<String> present, Predicate<String> leads) {
		StringBuilder kept = new StringBuilder();
		for (String line : text.split("\n", -1)) {
			Matcher condition = ONLY_WITH.matcher(line);
			boolean conditional = condition.matches();
			if (!conditional || present.test(condition.group(1))) {
				kept.append(kept.isEmpty() ? "" : "\n").append(conditional ? condition.group(2) : line);
			}
		}
		List<Span> spans = new ArrayList<>();
		Matcher mark = MARK.matcher(kept);
		int from = 0;
		while (mark.find()) {
			add(spans, kept.substring(from, mark.start()), false, "");
			if (mark.group(1) != null) {
				add(spans, mark.group(1), true, "");
			} else {
				add(spans, mark.group(2), false, leads.test(mark.group(3)) ? mark.group(3) : "");
			}
			from = mark.end();
		}
		add(spans, kept.substring(from), false, "");
		return spans;
	}

	/** Every address a text links to, whether it exists or not. */
	public static List<String> links(String text) {
		return MARK.matcher(text).results().map(found -> found.group(3)).filter(link -> link != null).toList();
	}

	private static void add(List<Span> spans, String text, boolean bold, String link) {
		if (!text.isEmpty()) {
			spans.add(new Span(text, bold, link));
		}
	}
}
