package com.vailor.kingdom.domain.person;

import java.util.Locale;

/** What someone who keeps watch has earned by it. Time alone is never enough, and neither is luck in one fight. */
public enum Rank {
	RECRUIT(0, 0),
	GUARD(2, 2),
	SERGEANT(5, 10),
	CAPTAIN(12, 30);

	/** Someone brought out of danger counts for this many monsters. */
	private static final int A_LIFE = 3;

	private final int watches;
	private final int deeds;

	Rank(int watches, int deeds) {
		this.watches = watches;
		this.deeds = deeds;
	}

	/** The least service that earns it. */
	public Service earnedBy() {
		return new Service(watches, deeds, 0, -1, 0);
	}

	/** The highest they have both the watches and the deeds for. */
	public static Rank of(Service service) {
		int deeds = service.beaten() + A_LIFE * service.saved();
		Rank earned = RECRUIT;
		for (Rank rank : values()) {
			if (service.watches() >= rank.watches && deeds >= rank.deeds) {
				earned = rank;
			}
		}
		return earned;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
