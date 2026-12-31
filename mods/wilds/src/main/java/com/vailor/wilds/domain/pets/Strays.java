package com.vailor.wilds.domain.pets;

import java.util.EnumMap;
import java.util.Map;

/** Which dogs without an owner live near a village, and how many. */
public final class Strays {
	/** Each with its share among the strays of cold, mild and hot villages. Each column adds up to 100. */
	public enum Breed {
		SHEEPDOG(10, 14, 8),
		HOUND(5, 13, 14),
		TERRIER(0, 13, 14),
		MOUNTAIN_DOG(34, 4, 0),
		DOBERMAN(0, 11, 14),
		POMERANIAN(10, 8, 4),
		STABYHOUN(5, 13, 5),
		HUSKY(36, 0, 0),
		CORGI(0, 12, 5),
		DACHSHUND(0, 10, 12),
		GREYHOUND(0, 2, 24);

		private final Map<Climate, Integer> share = new EnumMap<>(Climate.class);

		Breed(int cold, int mild, int hot) {
			share.put(Climate.COLD, cold);
			share.put(Climate.MILD, mild);
			share.put(Climate.HOT, hot);
		}

		public int share(Climate climate) {
			return share.get(climate);
		}
	}

	public enum Climate {
		/** A village of mountains and snow. */
		COLD,
		MILD,
		/** Desert and savanna. */
		HOT;

		/** @param temperature of the biome, as the game counts it */
		public static Climate of(float temperature) {
			return temperature < 0.3F ? COLD : temperature < 1 ? MILD : HOT;
		}
	}

	/** Strays that one village feeds. */
	static final int STRAYS = 2;
	/** With so many dogs about, owned or not, no stray joins them. */
	static final int DOGS = 6;

	private Strays() {
	}

	public static boolean isRoomForOne(int strays, int dogs) {
		return strays < STRAYS && dogs < DOGS;
	}

	/**
	 * @param temperature of the biome, as the game counts it
	 * @param roll        from 0 up to 1
	 */
	public static Breed breed(float temperature, float roll) {
		Climate climate = Climate.of(temperature);
		float left = roll * 100;
		for (Breed breed : Breed.values()) {
			left -= breed.share(climate);
			if (left < 0) {
				return breed;
			}
		}
		return Breed.SHEEPDOG;
	}
}
