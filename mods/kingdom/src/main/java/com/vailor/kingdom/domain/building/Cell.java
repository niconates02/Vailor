package com.vailor.kingdom.domain.building;

import org.jspecify.annotations.Nullable;

/**
 * What a survey needs to know about one block.
 *
 * @param light how brightly lamps and fires light it, 0 to 15. Daylight does not count.
 * @param openSky nothing above it keeps the rain off
 * @param sort groups blocks that look alike, so a room full of one thing is not called varied
 */
public record Cell(Matter matter, int light, boolean openSky, @Nullable String sort) {
	public enum Matter {
		/** The chunk is not loaded, so nobody can say. */
		UNKNOWN,
		/** Air, a torch, a ladder: a person fits here. */
		OPEN,
		/** Anything that stops people and rain: walls, glass, fences, stairs. */
		WALL,
		/** A door or gate. */
		DOOR,
		/** Open like air, and something to climb by. */
		LADDER,
		/** The head end of a bed. The foot end is FURNITURE. */
		BED,
		STORAGE,
		WORKSTATION,
		/** Solid things standing in a room. */
		FURNITURE,
		/** Another building's charter: its room is not ours. */
		CHARTER,
		STAKE,
		SOIL,
		/** Water that is not part of anything else. A room can have a pool in it. */
		WATER,
		/** Natural stone and ore. Holds up a roof like any wall. */
		STONE
	}

	public static final Cell UNKNOWN = new Cell(Matter.UNKNOWN, 0, false, null);

	public static Cell of(Matter matter) {
		return new Cell(matter, 0, false, null);
	}

	/** Whether the space flows through this block. */
	boolean isRoom() {
		return matter == Matter.OPEN || matter == Matter.LADDER || matter == Matter.CHARTER || matter == Matter.WATER;
	}
}
