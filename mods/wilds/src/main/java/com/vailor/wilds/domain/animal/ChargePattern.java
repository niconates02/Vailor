package com.vailor.wilds.domain.animal;

/** Circle, charge, veer off, circle again. The circling is the warning. */
public final class ChargePattern {
	public enum Phase {
		CIRCLING,
		CHARGING,
		VEERING_OFF
	}

	/** Ticks spent in each phase. A bite ends a charge early. */
	public record Rules(int circling, int charging, int veering) {
		public Rules {
			if (circling < 0 || charging <= 0 || veering <= 0) {
				throw new IllegalArgumentException("a charge takes time");
			}
		}
	}

	private final Rules rules;
	private Phase phase;
	private int ticks;

	/** @param warns false against small prey, which is charged at once */
	public ChargePattern(Rules rules, boolean warns) {
		this.rules = rules;
		this.phase = warns && rules.circling() > 0 ? Phase.CIRCLING : Phase.CHARGING;
	}

	/** One tick passes. */
	public Phase tick() {
		int length = switch (phase) {
			case CIRCLING -> rules.circling();
			case CHARGING -> rules.charging();
			case VEERING_OFF -> rules.veering();
		};
		if (++ticks > length) {
			enter(switch (phase) {
				case CIRCLING -> Phase.CHARGING;
				case CHARGING -> Phase.VEERING_OFF;
				case VEERING_OFF -> rules.circling() > 0 ? Phase.CIRCLING : Phase.CHARGING;
			});
		}
		return phase;
	}

	/** It bit, or was hit on the nose. Either way it turns away. */
	public void breakOff() {
		enter(Phase.VEERING_OFF);
	}

	private void enter(Phase next) {
		phase = next;
		ticks = 0;
	}

	public Phase phase() {
		return phase;
	}
}
