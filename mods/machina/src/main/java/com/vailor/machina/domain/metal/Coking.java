package com.vailor.machina.domain.metal;

/** The rules of a coke oven: coal bakes without air and burns on its own gas, so it needs no fuel but the coal itself. */
public final class Coking {
	/** For one coal, which becomes one coke. */
	public static final int TICKS = 300;
	/** How long the oven keeps hot when it has nothing to bake or no room, so that a slow hopper does not put it out. */
	public static final int TICKS_TO_GO_OUT = 1200;

	private Coking() {
	}
}
