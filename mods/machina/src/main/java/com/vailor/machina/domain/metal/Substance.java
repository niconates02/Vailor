package com.vailor.machina.domain.metal;

/**
 * Something that can be in a melt and is made of nothing else in it.
 *
 * @param meltsAt degrees; of no meaning for what is not a metal
 * @param home the mod whose ingot, nugget and block it is
 * @param piece the item that is one ingot's worth: an ingot, a gem or a pile of dust
 * @param mined whether it is found as ore; the others are only made
 * @param beside the metal that a little of lies in its ore; of no meaning for what is not mined
 * @param color as it looks when cold, 0xRRGGBB
 */
public record Substance(String id, Kind kind, int meltsAt, String home, String piece, boolean mined, String beside, int color) {
	/** Gems, dusts and what gives only its carbon never melt alone. They wait whole in the pot until they complete an alloy. */
	public enum Kind {
		METAL, GEM, DUST, FUEL
	}
}
