package com.vailor.household.domain.elf;

import java.util.UUID;
import java.util.random.RandomGenerator;

/** How an elf sounds, for life. They are quiet people: most of the time there is nothing to be heard of them. */
public enum Voice {
	HUMMER, MUMBLER, GREMLIN, WHEEZER;

	public enum Noise { MUTTER, JOB, UNHAPPY, CONTENT, HURT, DEATH }

	/** An elf makes a noise by itself once in so many ticks: every five to twelve minutes. */
	public static final int LEAST_REST = 6000;
	public static final int MOST_REST = 14_400;
	/** After one has spoken nobody near it does for so long. */
	public static final int SILENCE = 1200;
	public static final int HEARD = 16;
	/** Of so many slips it answers one. */
	public static final int ANSWERS = 3;

	public static Voice of(UUID elf) {
		return values()[Math.floorMod(elf.getLeastSignificantBits() ^ elf.getMostSignificantBits() >>> 7, values().length)];
	}

	/** No two of the same voice are quite alike. */
	public static float pitch(UUID elf, boolean young) {
		return (young ? 1.35F : 1) * (0.92F + 0.16F * Math.floorMod(elf.getMostSignificantBits(), 17) / 16);
	}

	/** What it says to itself. */
	public static Noise mood(float mood, RandomGenerator dice) {
		return mood < 0.35F ? Noise.UNHAPPY : mood > 0.7F && dice.nextInt(3) == 0 ? Noise.CONTENT : Noise.MUTTER;
	}
}
