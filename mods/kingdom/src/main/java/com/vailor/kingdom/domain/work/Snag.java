package com.vailor.kingdom.domain.work;

import com.vailor.kingdom.domain.mind.Reason;

/**
 * What stopped someone in their work.
 *
 * @param what the thing it is about, in words that can be said, such as "an axe". Can be empty.
 */
public record Snag(Reason why, String what) {
	public static Snag of(Reason why) {
		return new Snag(why, "");
	}

	/** Whether the ruler could do something about it, so it is worth mentioning. */
	public boolean isARequest() {
		return switch (why) {
			case NO_TOOL, NO_MATERIALS, STORE_FULL, NO_STATION -> true;
			default -> false;
		};
	}
}
