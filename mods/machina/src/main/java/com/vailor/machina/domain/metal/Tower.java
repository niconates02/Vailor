package com.vailor.machina.domain.metal;

/** The rules of a blast tower: iron and fuel go in at the top, and while air is blown in, pig iron and slag gather at the foot. */
public final class Tower {
	/** Blocks from the foot to the mouth. */
	public static final int LOWEST = 5;
	public static final int HIGHEST = 9;
	/** For one piece of iron with bellows at 32 turns a minute. */
	public static final int TICKS_TO_PIECE = 120;
	/** How long the fire keeps without any fuel, so that a slow hopper does not put it out. */
	public static final int TICKS_TO_GO_OUT = 1200;
	/** What a piece of raw iron gives, in nuggets. Anything else gives what it is worth. */
	public static final int NUGGETS_OF_RAW = 12;
	/** With limestone in the charge, which takes up the stone, raw iron gives this instead. */
	public static final int NUGGETS_OF_RAW_WITH_LIMESTONE = 15;
	/** How many pieces of raw iron one block of limestone serves. */
	public static final int PIECES_TO_LIMESTONE = 8;
	/** Coke burns so much longer than charcoal and coal. */
	public static final int COKE = 2;
	private static final int PIECES_TO_FUEL = 2;

	private Tower() {
	}

	/** How many pieces one charcoal or coal smelts: the longer the way down, the hotter they arrive. */
	public static int piecesToFuel(int height) {
		return PIECES_TO_FUEL + (Math.clamp(height, LOWEST, HIGHEST) - LOWEST) / 2;
	}
}
