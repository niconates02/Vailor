package com.vailor.guide.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How to build something, step by step. A step holds only what is added in it: slices from the front to the back, each a
 * drawing of rows of letters from the top down, where a space is nothing new. All slices of a plan are equally high.
 *
 * @param key   what each letter stands for, as a block with its state, such as {@code minecraft:oak_log[axis=x]}
 * @param front whether it is best seen from the front, as a windmill is, rather than from the side
 */
public record Plan(Map<Character, String> key, boolean front, List<List<List<String>>> steps) {
	/** Beyond this the blocks would be too small to tell apart. */
	public static final int LARGEST = 14;

	/**
	 * One block of a plan. South is towards the reader.
	 *
	 * @param east  counted from the left
	 * @param up    counted from the ground
	 * @param south 0 in front, negative behind
	 * @param fresh whether it is new in this step
	 */
	public record Block(int east, int up, int south, String state, boolean fresh) {
		/** Without its state. */
		public String id() {
			int bracket = state.indexOf('[');
			return bracket < 0 ? state : state.substring(0, bracket);
		}
	}

	private record Place(int east, int up, int south) {
	}

	public Plan {
		key = Map.copyOf(key);
		steps = steps.stream().map(slices -> slices.stream().map(List::copyOf).toList()).toList();
		if (steps.isEmpty()) {
			throw new IllegalArgumentException("a plan needs a step");
		}
		int height = steps.getFirst().isEmpty() ? 0 : steps.getFirst().getFirst().size();
		for (List<List<String>> slices : steps) {
			if (slices.isEmpty() || slices.size() > LARGEST || height > LARGEST) {
				throw new IllegalArgumentException("a step is empty or too large");
			}
			for (List<String> rows : slices) {
				if (rows.isEmpty() || rows.size() != height) {
					throw new IllegalArgumentException("every slice is " + height + " high, but not " + rows);
				}
				for (String row : rows) {
					if (row.length() > LARGEST) {
						throw new IllegalArgumentException("too wide: " + row);
					}
					for (char letter : row.toCharArray()) {
						if (letter != ' ' && !key.containsKey(letter)) {
							throw new IllegalArgumentException("nothing is said about '" + letter + "'");
						}
					}
				}
			}
		}
	}

	public int width() {
		return steps.stream().flatMap(List::stream).flatMap(List::stream).mapToInt(String::length).max().orElse(1);
	}

	public int height() {
		return steps.getFirst().getFirst().size();
	}

	public int depth() {
		return steps.stream().mapToInt(List::size).max().orElse(1);
	}

	/** Everything that stands after a step. What is new replaces what stood in its place. */
	public List<Block> after(int step) {
		Map<Place, Block> standing = new LinkedHashMap<>();
		for (int now = 0; now <= step; now++) {
			List<List<String>> slices = steps.get(now);
			for (int slice = 0; slice < slices.size(); slice++) {
				List<String> rows = slices.get(slice);
				for (int row = 0; row < rows.size(); row++) {
					for (int east = 0; east < rows.get(row).length(); east++) {
						String state = key.get(rows.get(row).charAt(east));
						if (state != null) {
							int up = rows.size() - 1 - row;
							standing.put(new Place(east, up, -slice), new Block(east, up, -slice, state, now == step));
						}
					}
				}
			}
		}
		return new ArrayList<>(standing.values());
	}
}
