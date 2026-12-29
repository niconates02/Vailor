package com.vailor.wilds.domain;

/** What a herd makes of a creature nearby, before distance is taken into account. */
public enum ThreatKind {
	/** Holding food out. Worth nothing, unless the herd remembers being hurt by it. */
	OFFERING_FOOD(0.0, true),
	/** Too quiet to raise any temperament's head. */
	SNEAKING_PLAYER(0.2, true),
	WALKING_PLAYER(0.55, true),
	SPRINTING_PLAYER(0.85, true),
	PREDATOR(0.95, true),
	MONSTER(1.0, true),
	/** Something that has hurt the herd. */
	ATTACKER(1.3, true),
	/** Hurt the herd but cannot be fought back, such as a creative-mode player. */
	UNTOUCHABLE_ATTACKER(1.3, false);

	private final double severity;
	private final boolean canBeFought;

	ThreatKind(double severity, boolean canBeFought) {
		this.severity = severity;
		this.canBeFought = canBeFought;
	}

	public double severity() {
		return severity;
	}

	public boolean canBeFought() {
		return canBeFought;
	}
}
