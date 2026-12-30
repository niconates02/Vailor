package com.vailor.machina.domain.metal;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks at a blast tower from its hearth, which is the middle of the lowest front row: rings of eight bricks around a hollow
 * middle, and the mouth in the middle of the topmost ring.
 *
 * @param places what is wrong, all in one layer, or empty if the tower is sound
 * @param height in blocks, 0 while the mouth is missing
 */
public record TowerPlan(Problem problem, List<Place> places, int height) {
	public enum Problem {
		NONE,
		/** Bricks are missing. The lowest layer with a gap is told of first. */
		GAP,
		BLOCKED,
		NO_MOUTH,
		TOO_LOW,
		TOO_HIGH
	}

	public enum What {
		BRICK,
		MOUTH,
		OPEN,
		OTHER,
		/** Not loaded, and taken to be right. */
		UNSEEN
	}

	/** Seen from the front: {@code across} -1 to 1 from left to right, {@code up} from the hearth, {@code deep} 0 to 2 from the front. */
	public record Place(int across, int up, int deep) {
	}

	@FunctionalInterface
	public interface Site {
		What at(Place place);
	}

	public boolean sound() {
		return problem == Problem.NONE;
	}

	public static TowerPlan look(Site site) {
		int mouth = -1;
		for (int up = 0; up < Tower.HIGHEST && mouth < 0; up++) {
			Place middle = new Place(0, up, 1);
			What what = site.at(middle);
			if (what == What.MOUTH) {
				mouth = up;
			} else if (what == What.BRICK || what == What.OTHER) {
				if (lowestGaps(site, up).isEmpty()) {
					return new TowerPlan(Problem.BLOCKED, List.of(middle), 0);
				}
				// It may be a roof high over a tower that is still being built.
				break;
			}
		}
		List<Place> gaps = lowestGaps(site, mouth < 0 ? Tower.LOWEST : mouth + 1);
		if (!gaps.isEmpty()) {
			return new TowerPlan(Problem.GAP, gaps, 0);
		}
		if (mouth >= 0) {
			return mouth + 1 < Tower.LOWEST ? new TowerPlan(Problem.TOO_LOW, List.of(new Place(0, mouth, 1)), 0)
					: new TowerPlan(Problem.NONE, List.of(), mouth + 1);
		}
		int top = Tower.LOWEST - 1;
		while (top + 1 < Tower.HIGHEST && gaps(site, top + 1).isEmpty()) {
			top++;
		}
		Place place = new Place(0, top, 1);
		// Where nothing is loaded, nothing is known to be missing.
		return site.at(place) == What.UNSEEN ? new TowerPlan(Problem.NONE, List.of(), top + 1)
				: new TowerPlan(top + 1 == Tower.HIGHEST && gaps(site, Tower.HIGHEST).isEmpty() ? Problem.TOO_HIGH : Problem.NO_MOUTH, List.of(place), 0);
	}

	private static List<Place> lowestGaps(Site site, int layers) {
		for (int up = 0; up < layers; up++) {
			List<Place> gaps = gaps(site, up);
			if (!gaps.isEmpty()) {
				return gaps;
			}
		}
		return List.of();
	}

	/** Every place in the ring of this layer without a brick, the front first. */
	private static List<Place> gaps(Site site, int up) {
		List<Place> gaps = new ArrayList<>();
		for (int deep = 0; deep < 3; deep++) {
			for (int across = -1; across <= 1; across++) {
				Place place = new Place(across, up, deep);
				boolean hearth = up == 0 && deep == 0 && across == 0;
				if ((across != 0 || deep != 1) && !hearth) {
					What what = site.at(place);
					if (what != What.BRICK && what != What.UNSEEN) {
						gaps.add(place);
					}
				}
			}
		}
		return gaps;
	}
}
