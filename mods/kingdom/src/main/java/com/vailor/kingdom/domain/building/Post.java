package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.work.Work;
import java.util.List;

/**
 * Work a building offers.
 *
 * @param id who does it, such as farmer. Saved with people, so it never changes.
 * @param places how many people can hold it in one building
 * @param from hour of the day the work starts; {@code until} may be past midnight
 * @param sleep when its holder goes to bed; {@code wake} when they rise
 * @param fights whether standing up to danger is part of it
 * @param suits traits that make someone good for it, and {@code unsuited} those that make them bad
 * @param work how it is done
 */
public record Post(String id, int places, double from, double until, double sleep, double wake, boolean fights,
		List<String> suits, List<String> unsuited, Work work) {
	public Post {
		suits = List.copyOf(suits);
		unsuited = List.copyOf(unsuited);
	}
}
