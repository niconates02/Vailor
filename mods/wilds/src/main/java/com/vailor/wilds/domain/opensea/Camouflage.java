package com.vailor.wilds.domain.opensea;

import java.util.List;

/** The colours an octopus can take. It takes the one nearest to what it sits on. */
public final class Camouflage {
	/** The main colour of each look, in the order of the looks: red, sand, coral. */
	private static final List<Integer> LOOKS = List.of(0xA43A30, 0xBAA274, 0xDE7A7A);

	private Camouflage() {
	}

	/** @param ground the colour of the ground, as red, green and blue */
	public static int lookFor(int ground) {
		int best = 0;
		for (int look = 1; look < LOOKS.size(); look++) {
			if (difference(LOOKS.get(look), ground) < difference(LOOKS.get(best), ground)) {
				best = look;
			}
		}
		return best;
	}

	private static int difference(int one, int other) {
		int red = (one >> 16 & 255) - (other >> 16 & 255);
		int green = (one >> 8 & 255) - (other >> 8 & 255);
		int blue = (one & 255) - (other & 255);
		return red * red + green * green + blue * blue;
	}
}
