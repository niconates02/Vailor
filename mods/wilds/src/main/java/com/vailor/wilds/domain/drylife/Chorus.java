package com.vailor.wilds.domain.drylife;

import java.util.function.IntUnaryOperator;

/**
 * One voice begins and the others answer, one after the other. Then all of them are quiet for a long while.
 *
 * @param quiet   ticks after a call in which nobody who took part begins another
 * @param first   ticks until the first answer
 * @param between ticks from one answer to the next
 * @param loose   how many ticks at most an answer comes late
 */
public record Chorus(int quiet, int first, int between, int loose) {
	public Chorus {
		if (first <= 0 || loose < 0 || between <= loose || quiet <= first) {
			throw new IllegalArgumentException("the voices would run into each other");
		}
	}

	/**
	 * @param place 0 for the first who answers
	 * @param below gives a random number from zero up to, but not including, its argument
	 */
	public int answersAfter(int place, IntUnaryOperator below) {
		return first + place * between + below.applyAsInt(loose + 1);
	}

	/** When those who took part may begin again. */
	public long quietUntil(long now) {
		return now + quiet;
	}
}
