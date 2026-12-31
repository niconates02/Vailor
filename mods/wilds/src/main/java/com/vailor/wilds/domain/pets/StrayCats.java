package com.vailor.wilds.domain.pets;

import com.vailor.wilds.domain.pets.Strays.Climate;

/** Which cats of a breed turn up near a village, beside the ordinary cats of the game. */
public final class StrayCats {
	/** Each with its share in cold, mild and hot villages. Each column adds up to 100. */
	public enum Breed {
		MAINE_COON(75, 25, 0),
		SCOTTISH_FOLD(25, 50, 0),
		BENGAL(0, 25, 45),
		SPHYNX(0, 0, 55);

		private final int cold;
		private final int mild;
		private final int hot;

		Breed(int cold, int mild, int hot) {
			this.cold = cold;
			this.mild = mild;
			this.hot = hot;
		}

		public int share(Climate climate) {
			return switch (climate) {
				case COLD -> cold;
				case MILD -> mild;
				case HOT -> hot;
			};
		}
	}

	/** Strays of a breed that one village feeds. */
	static final int STRAYS = 2;
	/** With so many cats of any kind about, no stray joins them. */
	static final int CATS = 8;

	private StrayCats() {
	}

	/** @param cats of every kind, the strays among them */
	public static boolean isRoomForOne(int strays, int cats) {
		return strays < STRAYS && cats < CATS;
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
		return Breed.SCOTTISH_FOLD;
	}
}
