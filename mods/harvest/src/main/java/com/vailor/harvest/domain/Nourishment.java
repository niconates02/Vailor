package com.vailor.harvest.domain;

/** What eating something gives. */
public record Nourishment(int hunger, float saturation) {
	/** Even the dullest meal fills a little. */
	public Nourishment atPercent(int percent) {
		if (hunger == 0) {
			return new Nourishment(0, saturation * percent / 100f);
		}
		return new Nourishment(Math.max(1, Math.round(hunger * percent / 100f)), saturation * percent / 100f);
	}
}
