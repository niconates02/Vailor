package com.vailor.refrain.domain;

/** How a gray allay feels: a little better or as always, and since when. Everybody works out from that how far its head and wings have risen. */
public record Cheer(boolean isUp, long since) {
	public static final int TAKES = 40;

	/** From 0, drooping, to 1. */
	public float at(double now) {
		double way = Math.clamp((now - since) / TAKES, 0.0, 1.0);
		double risen = way * way * (3 - 2 * way);
		return (float) (isUp ? risen : 1 - risen);
	}
}
