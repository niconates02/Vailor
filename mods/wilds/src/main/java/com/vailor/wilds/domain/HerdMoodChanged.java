package com.vailor.wilds.domain;

import java.util.Optional;
import java.util.UUID;

/** The herd's shared alertness crossed a threshold and its behaviour changed. */
public record HerdMoodChanged(
		UUID herdId, HerdMood from, HerdMood to, double alertness, int size, Spot centre, Optional<Threat> cause) {

	public boolean fellSilent() {
		return !from.isSilent() && to.isSilent();
	}

	public boolean calmed() {
		return from.isSilent() && !to.isSilent();
	}
}
