package com.vailor.wilds.infrastructure.pets;

/** An animal with one posture of its own that its model must know about: climbing, creeping, beating its chest. */
public interface Posing {
	/** Known on both sides. */
	boolean isPosing();
}
