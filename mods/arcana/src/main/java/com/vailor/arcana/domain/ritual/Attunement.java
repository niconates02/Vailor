package com.vailor.arcana.domain.ritual;

/** How far a player has grown through completed rituals. It never falls. */
public record Attunement(int points) {
	public static final Attunement NONE = new Attunement(0);

	public Attunement {
		if (points < 0) {
			throw new IllegalArgumentException("Attunement cannot be negative: " + points);
		}
	}

	/** The highest tier this player may perform. */
	public Tier tier() {
		Tier reached = Tier.FIRST;
		for (Tier tier : Tier.values()) {
			if (allows(tier)) {
				reached = tier;
			}
		}
		return reached;
	}

	public boolean allows(Tier tier) {
		return points >= tier.requiredAttunement();
	}

	/** Harder rituals teach more: each completion is worth its tier's level. */
	public Attunement afterCompleting(Tier tier) {
		return new Attunement((int) Math.min(Integer.MAX_VALUE, (long) points + tier.level()));
	}
}
