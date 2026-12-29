package com.vailor.kingdom.domain.work;

import com.vailor.kingdom.domain.Spot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * A whole tree that grew by itself.
 *
 * @param logs the uppermost first
 * @param roots where it stood on the ground, and new ones go
 */
public record Tree(List<Spot> logs, List<Spot> roots) {
	/** What matters about a block near a tree. */
	public enum Part {
		LOG,
		/** Leaves that grew. Those someone placed are {@link #BUILT}. */
		LEAVES,
		SOIL,
		/** Air, grass, vines, snow. */
		WILD,
		/** Anything people put there, and anything that is not known. */
		BUILT
	}

	private static final int MOST_LOGS = 160;
	private static final int LEAST_LEAVES = 5;

	/** @return the tree standing on this ground, or nothing if it is not one, or if anything built touches it */
	public static Optional<Tree> at(Spot foot, Function<Spot, Part> look) {
		if (look.apply(foot) != Part.LOG || look.apply(foot.below()) != Part.SOIL) {
			return Optional.empty();
		}
		var logs = new LinkedHashSet<Spot>();
		var leaves = new LinkedHashSet<Spot>();
		var queue = new ArrayDeque<Spot>();
		logs.add(foot);
		queue.add(foot);
		while (!queue.isEmpty()) {
			Spot log = queue.remove();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						Spot near = log.offset(dx, dy, dz);
						switch (look.apply(near)) {
							case LOG -> {
								if (logs.add(near)) {
									queue.add(near);
								}
							}
							case LEAVES -> leaves.add(near);
							case BUILT -> {
								return Optional.empty();
							}
							default -> {
							}
						}
					}
				}
			}
			if (logs.size() > MOST_LOGS) {
				return Optional.empty();
			}
		}
		if (leaves.size() < LEAST_LEAVES) {
			return Optional.empty();
		}
		var topDown = new ArrayList<>(logs);
		topDown.sort(Comparator.comparingInt(Spot::y).reversed());
		return Optional.of(new Tree(topDown, logs.stream().filter(log -> look.apply(log.below()) == Part.SOIL).toList()));
	}
}
