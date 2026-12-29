package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import java.util.List;

/**
 * Something that keeps a building from being used, in a form that can be said and shown.
 *
 * @param key names the sentence that says it
 * @param where the places to point at, nearest first. Empty when it is nowhere in particular.
 */
public record Shortfall(String key, int needed, int found, List<Spot> where) {
	public static final String OPEN_TO_SKY = "open_to_sky";
	public static final String TOO_LARGE = "too_large";
	public static final String NO_ROOM = "no_room";
	public static final String SHARED_ROOM = "shared_room";
	/** A door set lower than the floor of the room, so that nobody fits through. */
	public static final String SUNKEN_DOOR = "sunken_door";
	public static final String OUTSIDE_LAND = "outside_land";

	public Shortfall {
		where = List.copyOf(where);
	}

	static Shortfall plain(String key, Spot... where) {
		return new Shortfall(key, 0, 0, List.of(where));
	}
}
