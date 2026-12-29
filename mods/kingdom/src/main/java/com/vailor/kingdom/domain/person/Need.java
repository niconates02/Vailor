package com.vailor.kingdom.domain.person;

import java.util.Locale;

/** What a person has to have to be well. */
public enum Need {
	FOOD,
	REST,
	COMPANY,
	SAFETY,
	PURPOSE;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
