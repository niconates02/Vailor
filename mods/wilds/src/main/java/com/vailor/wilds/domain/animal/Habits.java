package com.vailor.wilds.domain.animal;

import java.util.Optional;

/**
 * Everything about an animal's way of life that is a number rather than behaviour.
 *
 * @param homeRange blocks it roams from where it first settled, 0 for a wanderer
 * @param chase     when it gives up on anything it goes after
 * @param trust     how a player wins it over, if anyone can
 */
public record Habits(DailyRhythm rhythm, Diet diet, int homeRange, Chase.Limits chase, Optional<Trust.Rules> trust) {
	private static final Chase.Limits ORDINARY_CHASE = new Chase.Limits(400, 32, 100);

	/** A grazer that wanders and cannot be tamed. Add what makes the animal different. */
	public static Habits active(DailyRhythm rhythm) {
		return new Habits(rhythm, Diet.GRAZER, 0, ORDINARY_CHASE, Optional.empty());
	}

	public Habits eating(Diet diet) {
		return new Habits(rhythm, diet, homeRange, chase, trust);
	}

	public Habits livingWithin(int homeRange) {
		return new Habits(rhythm, diet, homeRange, chase, trust);
	}

	public Habits chasing(Chase.Limits chase) {
		return new Habits(rhythm, diet, homeRange, chase, trust);
	}

	public Habits wonBy(Trust.Rules trust) {
		return new Habits(rhythm, diet, homeRange, chase, Optional.of(trust));
	}
}
