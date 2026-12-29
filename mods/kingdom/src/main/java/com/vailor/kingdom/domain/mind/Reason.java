package com.vailor.kingdom.domain.mind;

import java.util.Locale;

/** Why someone does what they do, or does not work. Each has a sentence the player can read. */
public enum Reason {
	HUNGRY,
	TIRED,
	BEDTIME,
	WORKTIME,
	LONELY,
	NOTHING_PRESSING,
	RAIN,
	DARK,
	UNEASY,
	DANGER,
	DEFENDING,
	SOMEONE_HURT,
	ORDERED,
	FAR_FROM_HOME,
	GRIEF,
	ALARM,
	FEAST,
	CURFEW,
	MEALTIME,
	// Only reasons not to work:
	NO_POST,
	OFF_HOURS,
	WORKPLACE_LACKING,
	CANNOT_REACH,
	NO_TOOL,
	NO_MATERIALS,
	NO_STATION,
	STORE_FULL,
	ENOUGH_MADE,
	NOTHING_READY,
	NOTHING_TO_CARRY,
	FORBIDDEN,
	NOT_IN_THE_MOOD;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
