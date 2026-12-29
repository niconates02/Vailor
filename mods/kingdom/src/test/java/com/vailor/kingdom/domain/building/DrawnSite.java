package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Cell.Matter;
import java.util.HashMap;
import java.util.Map;

/**
 * A place drawn floor by floor. {@code #} wall, {@code .} space, {@code D} door, {@code B} bed,
 * {@code C} chest, {@code W} workstation, {@code F} furniture, {@code @} a charter, {@code H} a ladder, {@code ?} not loaded.
 * Everything outside the drawing is open air under the sky, on solid ground.
 */
final class DrawnSite implements SurveySite {
	private final Map<Spot, Matter> drawn = new HashMap<>();
	private final Map<Spot, Integer> light = new HashMap<>();
	private int brightness = 10;
	int looks;

	/** @param rows one string per z, for each y in {@code fromY..toY} */
	DrawnSite storey(int fromY, int toY, String... rows) {
		for (int y = fromY; y <= toY; y++) {
			for (int z = 0; z < rows.length; z++) {
				for (int x = 0; x < rows[z].length(); x++) {
					drawn.put(new Spot(x, y, z), matter(rows[z].charAt(x)));
				}
			}
		}
		return this;
	}

	DrawnSite put(int x, int y, int z, char what) {
		drawn.put(new Spot(x, y, z), matter(what));
		return this;
	}

	DrawnSite lit(int level) {
		brightness = level;
		return this;
	}

	DrawnSite lit(int x, int y, int z, int level) {
		light.put(new Spot(x, y, z), level);
		return this;
	}

	private static Matter matter(char c) {
		return switch (c) {
			case '#' -> Matter.WALL;
			case '.' -> Matter.OPEN;
			case 'D' -> Matter.DOOR;
			case 'B' -> Matter.BED;
			case 'C' -> Matter.STORAGE;
			case 'W' -> Matter.WORKSTATION;
			case 'F' -> Matter.FURNITURE;
			case '@' -> Matter.CHARTER;
			case 'H' -> Matter.LADDER;
			case 'S' -> Matter.STAKE;
			case 's' -> Matter.SOIL;
			case '?' -> Matter.UNKNOWN;
			default -> throw new IllegalArgumentException("What is " + c);
		};
	}

	@Override
	public Cell at(Spot spot) {
		looks++;
		Matter matter = drawn.get(spot);
		if (matter == null) {
			matter = spot.y() < 0 ? Matter.WALL : Matter.OPEN;
		}
		return new Cell(matter, light.getOrDefault(spot, brightness), isUnderSky(spot), null);
	}

	private boolean isUnderSky(Spot spot) {
		for (int y = spot.y() + 1; y < 80; y++) {
			Matter above = drawn.get(new Spot(spot.x(), y, spot.z()));
			if (above != null && above != Matter.OPEN) {
				return false;
			}
		}
		return true;
	}
}
