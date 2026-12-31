package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.Threat;

/** An animal that shares its fear with a herd. Extend {@code WildAnimal} and hold one {@link HerdBond}. */
public interface HerdAnimal {
	/** Animals of one society may form one herd, whatever their species. */
	public enum Society {
		ELEPHANTS,
		GRAZERS,
		DEER,
		BISON,
		WARTHOGS,
		BIGHORNS
	}

	Society society();

	HerdBond bond();

	/** How far it sees danger coming. */
	default double lookout() {
		return Threat.SENSE_RANGE;
	}
}
