package com.vailor.wilds.infrastructure.kit;

/** Where an animal is at home. Decides its path-finding, steering, breathing and which spawn spots fit. */
public enum Locomotion {
	/** Walks. Swims only to keep its head up. */
	LAND,
	/** Swims well and walks too: alligator, otter, hippo. Never drowns. */
	AMPHIBIOUS,
	/** Lives in water and suffocates out of it. */
	SWIMMER
}
