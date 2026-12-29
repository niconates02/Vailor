package com.vailor.kingdom.domain.work;

import java.util.List;

/**
 * How the work of a post is done, read from data.
 *
 * @param way which of the ways this mod knows, such as {@code make} or {@code fish}
 * @param tool the tools that serve, as a tag or an item, or nothing if bare hands do
 * @param toolName what to call one when asking for it
 * @param needsTool whether nothing can be done without
 * @param uses goods that stay at the workplace, because the work takes them
 * @param crafts what is made, for those who make things
 * @param repairs stations where worn tools are mended, if that is part of it
 */
public record Work(String way, String tool, String toolName, boolean needsTool, List<String> uses, List<Craft> crafts, List<String> repairs) {
	public static final Work ATTEND = new Work("attend", "", "", false, List.of(), List.of(), List.of());

	public Work {
		uses = List.copyOf(uses);
		crafts = List.copyOf(crafts);
		repairs = List.copyOf(repairs);
	}
}
