package com.vailor.wilds.domain.pets;

/** Which dogs without an owner live near a village, and how many. */
public final class Strays {
	public enum Breed {
		SHEEPDOG,
		HOUND,
		TERRIER,
		MOUNTAIN_DOG
	}

	/** Strays that one village feeds. */
	static final int STRAYS = 2;
	/** With so many dogs about, owned or not, no stray joins them. */
	static final int DOGS = 6;
	/** Colder than this is a village of mountains and snow. */
	static final float COLD = 0.3F;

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
		if (temperature < COLD) {
			return roll < 0.6F ? Breed.MOUNTAIN_DOG : roll < 0.8F ? Breed.SHEEPDOG : Breed.HOUND;
		}
		return roll < 0.33F ? Breed.SHEEPDOG : roll < 0.63F ? Breed.HOUND : roll < 0.93F ? Breed.TERRIER : Breed.MOUNTAIN_DOG;
	}
}
