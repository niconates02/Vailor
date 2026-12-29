package com.vailor.wilds.domain.ocean;

/**
 * When an animal carries a swimmer up for air, and when it stops. Times are in ticks.
 *
 * @param airShare share of its breath below which a swimmer is in trouble
 * @param longest  ticks after which it gives up, reached the surface or not
 * @param breather ticks it waits at the surface with the swimmer on its back
 * @param rest     ticks until it helps again after a rescue that succeeded
 */
public record Rescue(double airShare, int longest, int breather, int rest) {
	/** Ticks before it tries again when it lost the swimmer or came too late. */
	private static final int TRIES_AGAIN_AFTER = 10;

	public Rescue {
		if (!(airShare > 0 && airShare < 1) || longest <= breather || breather < 0 || rest < 0) {
			throw new IllegalArgumentException("a rescue has to end");
		}
	}

	public boolean isInTrouble(boolean underWater, int air, int fullBreath) {
		return underWater && air < fullBreath * airShare;
	}

	/** @param breathed ticks the swimmer has had its head above water since it was picked up */
	public boolean isOver(int ticks, int breathed) {
		return ticks >= longest || breathed >= breather;
	}

	/** Only a swimmer who got their breath back has been helped. */
	public int restAfter(int breathed) {
		return breathed >= breather ? rest : TRIES_AGAIN_AFTER;
	}
}
