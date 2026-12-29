package com.vailor.dread.domain;

import java.util.Arrays;

/** Saved by name: never rename one. */
public enum DouseStage {
	/** In the dark, waiting for somebody. */
	LURKING,
	/** After the light furthest from its player. */
	GROPING,
	/** It has hold of a flame, and the flame gutters. */
	DRAWING,
	/** Nothing burns between it and its player any more. */
	CLOSING,
	/** Light drove it back, or it has had its touch. */
	RECOILING,
	/** Done for this visit. */
	LEAVING;

	public static DouseStage byName(String name) {
		return Arrays.stream(values()).filter(stage -> stage.name().equals(name)).findFirst().orElse(LURKING);
	}
}
