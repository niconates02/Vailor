package com.vailor.kingdom.domain.work;

import java.util.List;

/**
 * One way a post makes things, read from data. Blocks, items and kinds of recipe are named the way the
 * game names them, a tag with {@code #} in front, so goods from any mod fit in.
 *
 * @param recipes the kind of recipe, such as {@code minecraft:crafting}
 * @param stations the blocks it can be done at
 * @param makes what is made unasked
 * @param onRequest what is made only when the ruler wants some kept
 * @param keep how many to have in store before stopping
 * @param together whether {@code keep} counts everything this craft makes as one, or each thing alone
 * @param ticks how long one takes someone new to it
 * @param fuel whether it takes something to burn
 * @param sound what it sounds like
 * @param asks what to ask for when there is nothing to work with, in plain words
 */
public record Craft(String recipes, List<String> stations, List<String> makes, List<String> onRequest, int keep, boolean together, int ticks,
		boolean fuel, String sound, String asks) {
	public Craft {
		stations = List.copyOf(stations);
		makes = List.copyOf(makes);
		onRequest = List.copyOf(onRequest);
	}
}
