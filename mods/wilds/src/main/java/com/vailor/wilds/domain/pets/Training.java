package com.vailor.wilds.domain.pets;

import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What one dog has learned. It tries a trick now and then before it knows it, and a treat right afterwards
 * is what teaches it. Nothing learned is ever lost.
 */
public final class Training {
	/** Treats until it knows a trick. */
	public static final int LESSONS = 3;
	/** Ticks after a trick in which a treat still means "well done". */
	public static final int REMEMBERS_FOR = 100;
	private static final float TRIES = 0.5F;
	private static final float SURER = 0.2F;

	private final int[] rewards = new int[Trick.values().length];
	private @Nullable Trick last;
	private boolean goesOn = true;
	private long rewardedUntil = Long.MIN_VALUE;

	public static Training of(List<Integer> remembered) {
		Training training = new Training();
		for (int i = 0; i < Math.min(remembered.size(), training.rewards.length); i++) {
			training.rewards[i] = Math.clamp(remembered.get(i), 0, LESSONS);
		}
		return training;
	}

	/** For saving, in the order of {@link Trick}. */
	public List<Integer> rewards() {
		return Arrays.stream(rewards).boxed().toList();
	}

	public int rewards(Trick trick) {
		return rewards[trick.ordinal()];
	}

	public boolean knows(Trick trick) {
		return rewards(trick) >= LESSONS;
	}

	/**
	 * What to ask for now: the same again while it is being taught or did not understand, otherwise the next.
	 * So a player who gives a treat each time teaches one trick after the other.
	 */
	public Trick ask() {
		last = last == null ? Trick.SIT : goesOn ? last.next() : last;
		return last;
	}

	/**
	 * Whether it does what was asked.
	 *
	 * @param roll from 0 up to 1
	 */
	public boolean obeys(Trick trick, float roll) {
		boolean does = knows(trick) || roll < TRIES + SURER * rewards(trick);
		goesOn = does;
		return does;
	}

	/** It did it at this moment. */
	public void performed(Trick trick, long now) {
		rewardedUntil = knows(trick) ? Long.MIN_VALUE : now + trick.ticks() + REMEMBERS_FOR;
	}

	/** Whether a treat now would teach it something. */
	public boolean deservesTreat(long now) {
		return last != null && now < rewardedUntil;
	}

	/** One treat for one performance. The trick it was for. */
	public Trick reward() {
		if (last == null) {
			throw new IllegalStateException("it has done nothing yet");
		}
		rewardedUntil = Long.MIN_VALUE;
		rewards[last.ordinal()] = Math.min(LESSONS, rewards(last) + 1);
		goesOn = knows(last);
		return last;
	}
}
