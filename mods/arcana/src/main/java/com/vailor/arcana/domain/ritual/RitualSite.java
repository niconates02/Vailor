package com.vailor.arcana.domain.ritual;

/** What a ritual needs to see of the world around its altar. Looking never changes anything. */
public interface RitualSite {
	boolean isPedestal(Offset at);

	boolean hasBlock(Offset at, Requirement wanted);

	/** True if the pedestal at this place holds an offering that meets the requirement. */
	boolean hasOffering(Offset pedestal, Requirement wanted);
}
