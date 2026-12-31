package com.vailor.wilds.domain.pets;

/** What a dog can learn to do when it is asked, in the order in which it is asked. */
public enum Trick {
	SIT(60),
	GIVE_PAW(60),
	LIE_DOWN(60),
	ROLL_OVER(34),
	SPEAK(36);

	/** Ticks from one bark to the next when it speaks. */
	public static final int BARKS_EVERY = 12;
	private final int ticks;

	Trick(int ticks) {
		this.ticks = ticks;
	}

	/** How long it takes. */
	public int ticks() {
		return ticks;
	}

	public Trick next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
