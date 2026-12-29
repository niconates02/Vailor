package com.vailor.kingdom.domain.realm;

import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Something someone would like the ruler to do for them. Nothing bad comes of leaving it.
 *
 * @param what the flower, colour, post or name it is about, or nothing
 * @param about the building it concerns, or for {@link Kind#MOVE_IN} the friend
 * @param had how much of it there was when they asked, for telling whether there is more now
 */
public record Wish(Kind kind, String what, @Nullable UUID about, double had, long since) {
	/** The names are saved, so they never change. */
	public enum Kind {
		WINDOW, FLOWER, BED, COSIER, MOVE_IN, POST, NAMED_TOOL;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
