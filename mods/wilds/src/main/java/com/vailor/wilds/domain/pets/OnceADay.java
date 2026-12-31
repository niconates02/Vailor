package com.vailor.wilds.domain.pets;

/** Something that takes a day before it can happen again: wool that grows back, a cat that has had its fish. */
public record OnceADay(long nextAt) {
	public static final int DAY = 24000;
	public static final OnceADay READY = new OnceADay(0);

	public boolean isReady(long now) {
		return now >= nextAt;
	}

	public OnceADay done(long now) {
		return new OnceADay(now + DAY);
	}
}
