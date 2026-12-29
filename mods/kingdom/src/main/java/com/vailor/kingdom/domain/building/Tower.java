package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Cell.Matter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Looks at a tower the way somebody would who has to climb it: from the platform where the charter
 * hangs, down ladders and stairs, to the open ground.
 */
public final class Tower {
	/** The most places stepped on. */
	private static final int MAX_STEPS = 2048;
	private static final int MAX_PLATFORM = 81;
	private static final int DEEPEST = 48;
	/** How far away from the platform nothing may stand in the way. */
	private static final int SEES = 8;
	private static final int BESIDE = 3;
	private static final int[][] ROUND = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

	private final SurveySite site;
	private final Set<Spot> storage = new LinkedHashSet<>();
	private boolean unknown;

	private Tower(SurveySite site) {
		this.site = site;
	}

	public static Survey survey(SurveySite site, Spot charter, BuildingKind kind) {
		return new Tower(site).survey(charter, kind);
	}

	/** Every step from the ground up to the platform, or nothing if there is no such way now. */
	public static List<Spot> wayUp(SurveySite site, Spot charter, BuildingKind kind) {
		var tower = new Tower(site);
		Spot start = tower.standingBy(charter);
		return start == null ? List.of() : tower.down(start, needed(kind, Requirement.Subject.HEIGHT)).reversed();
	}

	private static int needed(BuildingKind kind, Requirement.Subject what) {
		return kind.requirements().stream().filter(requirement -> requirement.what() == what).mapToInt(Requirement::amount).findFirst().orElse(1);
	}

	private Survey survey(Spot charter, BuildingKind kind) {
		Spot start = standingBy(charter);
		if (unknown) {
			return Survey.UNFINISHED;
		}
		if (start == null) {
			return Survey.failed(Shortfall.plain(Shortfall.NO_ROOM));
		}
		List<Spot> platform = platform(start);
		int height = height(platform, start.y());
		List<Spot> way = down(start, needed(kind, Requirement.Subject.HEIGHT));
		int view = view(platform);
		if (unknown) {
			return Survey.UNFINISHED;
		}
		var shortfalls = new ArrayList<Shortfall>();
		for (Requirement requirement : kind.requirements()) {
			int found = switch (requirement.what()) {
				case FLOOR -> platform.size();
				case HEIGHT -> height;
				// Without the height there is no telling where the way up should begin.
				case WAY_UP -> way.isEmpty() && height >= needed(kind, Requirement.Subject.HEIGHT) ? 0 : 1;
				case VIEW -> view;
				case STORAGE -> storage.size();
				default -> requirement.amount();
			};
			if (found < requirement.amount()) {
				shortfalls.add(new Shortfall(requirement.what().key(), requirement.amount(), found, List.of()));
			}
		}
		var all = new ArrayList<>(platform);
		all.addAll(way);
		return new Survey(true, shortfalls, Box.around(all), List.of(), List.copyOf(storage), List.of(), List.of(), platform.size(), 0.5);
	}

	// ---- Standing and stepping

	private Matter matter(Spot spot) {
		Matter matter = site.at(spot).matter();
		if (matter == Matter.UNKNOWN) {
			unknown = true;
		} else if (matter == Matter.STORAGE) {
			storage.add(spot);
		}
		return matter;
	}

	private boolean isFree(Spot spot) {
		return switch (matter(spot)) {
			case OPEN, LADDER, CHARTER, DOOR, STAKE -> true;
			default -> false;
		};
	}

	private boolean fits(Spot feet) {
		return isFree(feet) && isFree(feet.above());
	}

	/** On something firm, on a ladder, or at the top of one. */
	private boolean isHeld(Spot feet) {
		return matter(feet) == Matter.LADDER || matter(feet.below()) == Matter.LADDER || isFirm(feet);
	}

	private boolean isFirm(Spot feet) {
		return switch (matter(feet.below())) {
			case OPEN, LADDER, CHARTER, DOOR, STAKE, WATER, UNKNOWN -> false;
			default -> true;
		};
	}

	/** Where someone reading the charter stands. */
	private @Nullable Spot standingBy(Spot charter) {
		for (int below = 0; below <= 2; below++) {
			Spot feet = charter.offset(0, -below, 0);
			if (!isFree(feet)) {
				return null;
			}
			if (fits(feet) && isFirm(feet)) {
				return feet;
			}
		}
		return null;
	}

	private List<Spot> platform(Spot start) {
		var found = new LinkedHashSet<Spot>();
		var queue = new ArrayDeque<Spot>();
		found.add(start);
		queue.add(start);
		while (!queue.isEmpty() && found.size() < MAX_PLATFORM) {
			Spot spot = queue.remove();
			for (int side = 0; side < 4; side++) {
				Spot next = spot.offset(ROUND[side][0], 0, ROUND[side][1]);
				if (!found.contains(next) && fits(next) && isFirm(next)) {
					found.add(next);
					queue.add(next);
				}
			}
		}
		return List.copyOf(found);
	}

	/** The shortest way to open ground at least so far down, the platform first. */
	private List<Spot> down(Spot start, int height) {
		Map<Spot, Spot> from = new HashMap<>();
		var queue = new ArrayDeque<Spot>();
		from.put(start, start);
		queue.add(start);
		while (!queue.isEmpty() && from.size() < MAX_STEPS) {
			Spot spot = queue.remove();
			if (spot.y() <= start.y() - height && isFirm(spot) && site.at(spot.above()).openSky()) {
				return back(from, spot);
			}
			for (Spot next : steps(spot)) {
				if (from.putIfAbsent(next, spot) == null) {
					queue.add(next);
				}
			}
		}
		return List.of();
	}

	private static List<Spot> back(Map<Spot, Spot> from, Spot end) {
		var way = new ArrayList<Spot>();
		for (Spot at = end; !from.get(at).equals(at); at = from.get(at)) {
			way.add(at);
		}
		way.add(from.keySet().stream().filter(spot -> from.get(spot).equals(spot)).findFirst().orElseThrow());
		return way.reversed();
	}

	/** Every step works both ways: a drop nobody could climb again is no way. */
	private Collection<Spot> steps(Spot spot) {
		var steps = new ArrayList<Spot>();
		for (int side = 0; side < 4; side++) {
			Spot beside = spot.offset(ROUND[side][0], 0, ROUND[side][1]);
			if (fits(beside) && isHeld(beside)) {
				steps.add(beside);
			}
			Spot up = beside.above();
			if (isFirm(spot) && isFree(spot.offset(0, 2, 0)) && fits(up) && isFirm(up)) {
				steps.add(up);
			}
			Spot down = beside.below();
			if (fits(beside) && isFree(down) && isFirm(down) && isFirm(spot)) {
				steps.add(down);
			}
		}
		if (matter(spot) == Matter.LADDER && fits(spot.above()) && isHeld(spot.above())) {
			steps.add(spot.above());
		}
		if (matter(spot.below()) == Matter.LADDER) {
			steps.add(spot.below());
		}
		return steps;
	}

	// ---- What it is good for

	/** How far the platform stands over the ground beside it. Two of eight sides may be higher, for the stairs. */
	private int height(List<Spot> platform, int y) {
		Box bounds = Box.around(platform);
		var depths = new ArrayList<Integer>();
		for (int[] way : ROUND) {
			Spot beside = edge(bounds, way, y).offset(way[0] * BESIDE, 0, way[1] * BESIDE);
			int down = 0;
			while (down < DEEPEST && !unknown && isFree(beside.offset(0, -down - 1, 0))) {
				down++;
			}
			depths.add(down);
		}
		return depths.stream().sorted().skip(2).findFirst().orElseThrow();
	}

	private static Spot edge(Box bounds, int[] way, int y) {
		Spot middle = bounds.middle();
		return new Spot(way[0] > 0 ? bounds.max().x() : way[0] < 0 ? bounds.min().x() : middle.x(), y,
				way[1] > 0 ? bounds.max().z() : way[1] < 0 ? bounds.min().z() : middle.z());
	}

	private int view(List<Spot> platform) {
		Box bounds = Box.around(platform);
		int open = 0;
		for (int[] way : ROUND) {
			Spot eye = edge(bounds, way, platform.getFirst().y()).above();
			boolean clear = true;
			for (int far = 1; far <= SEES && clear; far++) {
				clear = isFree(eye.offset(way[0] * far, 0, way[1] * far));
			}
			open += clear ? 1 : 0;
		}
		return open;
	}
}
