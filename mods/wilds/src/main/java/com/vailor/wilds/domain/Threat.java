package com.vailor.wilds.domain;

import java.util.UUID;

/** Something the herd can sense at a given place. */
public record Threat(UUID source, ThreatKind kind, Spot at) {
	/** Beyond this many blocks nothing is noticed. */
	public static final double SENSE_RANGE = 20;

	/** Alarm this causes to an animal standing at {@code spot}, 0 to 1. Rises steeply over the last few blocks. */
	public double pressureOn(Spot spot) {
		double closeness = 1 - at.distanceSquaredTo(spot) / (SENSE_RANGE * SENSE_RANGE);
		return Math.clamp(kind.severity() * closeness, 0.0, 1.0);
	}

	Threat asAttacker() {
		return new Threat(source, ThreatKind.ATTACKER, at);
	}
}
