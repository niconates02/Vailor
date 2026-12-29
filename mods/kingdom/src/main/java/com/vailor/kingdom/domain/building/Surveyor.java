package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.style.Grade;
import com.vailor.kingdom.domain.style.Facts;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Cell.Matter;
import com.vailor.kingdom.domain.work.Quarry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Walks a building from its charter and says what is there and what is missing.
 *
 * <p>A room is the space reachable without passing a wall or a door. Rooms behind inner doors belong
 * to the building too, unless they lead outside or have a charter of their own. The number of blocks
 * looked at is limited, however the place is built.
 */
public final class Surveyor {
	/** The most room one building may have, in blocks of space. */
	public static final int MAX_SPACE = 4096;
	/** How far apart two corner stakes may stand. */
	public static final int MAX_STAKE_GAP = 32;
	/** Stakes this much higher or lower than each other are not one plot. */
	private static final int MAX_STAKE_RISE = 3;
	/** The most places pointed out for one shortfall. */
	private static final int MAX_SHOWN = 12;
	/** A few dim corners are forgiven. */
	private static final double DARK_SHARE_ALLOWED = 0.1;
	private static final int FLUE = 2;
	private static final int TALLEST_FLUE = 32;
	private static final int[][] SIDES = {{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};

	private Surveyor() {
	}

	// ---- Enclosed buildings

	/** @param start the open block the charter hangs in */
	public static Survey enclosed(SurveySite site, Spot start, BuildingKind kind) {
		var walk = new Walk(site, start);
		Room first = walk.room(start, MAX_SPACE);
		switch (first.end) {
			case UNKNOWN -> {
				return Survey.UNFINISHED;
			}
			case SKY -> {
				return Survey.failed(Shortfall.plain(Shortfall.OPEN_TO_SKY, first.endedAt));
			}
			case LIMIT -> {
				return Survey.failed(new Shortfall(Shortfall.TOO_LARGE, MAX_SPACE, first.space.size(), List.of()));
			}
			case FOREIGN_CHARTER -> {
				return Survey.failed(Shortfall.plain(Shortfall.SHARED_ROOM, first.endedAt));
			}
			case WALLS -> {
			}
		}
		if (first.space.isEmpty()) {
			return Survey.failed(Shortfall.plain(Shortfall.NO_ROOM));
		}
		return walk.throughInnerDoors(first) ? describe(site, walk, kind) : Survey.UNFINISHED;
	}

	private static Survey describe(SurveySite site, Walk walk, BuildingKind kind) {
		List<Spot> floor = walk.space.stream().filter(spot -> isFloor(site, walk, spot)).toList();
		var shortfalls = new ArrayList<Shortfall>();
		for (Requirement requirement : kind.requirements()) {
			Shortfall missing = switch (requirement.what()) {
				case BED -> tooFew(requirement, walk.beds.size());
				case ENTRANCE -> walk.entrances.isEmpty() && !walk.sunkenDoors.isEmpty()
						? new Shortfall(Shortfall.SUNKEN_DOOR, 0, 0, walk.sunkenDoors) : tooFew(requirement, walk.entrances.size());
				case FLOOR -> tooFew(requirement, floor.size());
				case STORAGE -> tooFew(requirement, walk.storage.size());
				case WORKSTATION -> tooFew(requirement, walk.workstations.size());
				case LIGHT -> tooDark(site, requirement, floor);
				case THRONE -> tooFew(requirement, (int) walk.space.stream().filter(above -> isThrone(site, above.below())).count());
				case BANNER -> tooFew(requirement, (int) walk.space.stream().filter(site::isBanner).count());
				case STAKE, SOIL, WATER, STONE, HEIGHT, WAY_UP, VIEW -> null;
			};
			if (missing != null) {
				shortfalls.add(missing);
			}
		}
		double light = averageLight(site, floor);
		return new Survey(true, shortfalls, Box.around(walk.space), walk.beds, walk.storage, walk.workstations, walk.entrances, floor.size(),
				Comfort.of(floor.size(), walk.space.size(), walk.beds.size(), light, walk.sorts.size()),
				Grade.judge(Facts.of(walk.space, site::look, floor.size(), walk.sorts.size(), light)));
	}

	/** Any chair will do, if whoever sits in it has their back covered. */
	private static boolean isThrone(SurveySite site, Spot chair) {
		Spot behind = site.behindChair(chair);
		return behind != null && !site.at(behind).isRoom();
	}

	private static boolean isFloor(SurveySite site, Walk walk, Spot spot) {
		Matter below = site.at(spot.below()).matter();
		return (below == Matter.WALL || below == Matter.STONE) && walk.space.contains(spot.above());
	}

	private static @Nullable Shortfall tooFew(Requirement requirement, int found) {
		return found >= requirement.amount() ? null
				: new Shortfall(requirement.what().key(), requirement.amount(), found, List.of());
	}

	private static @Nullable Shortfall tooDark(SurveySite site, Requirement requirement, List<Spot> floor) {
		List<Spot> dark = floor.stream().filter(spot -> site.at(spot).light() < requirement.amount()).toList();
		return dark.size() <= floor.size() * DARK_SHARE_ALLOWED ? null
				: new Shortfall(requirement.what().key(), requirement.amount(), dark.size(), spread(dark));
	}

	/** A few spots from all over the list, so the whole dark area is shown and not just one corner. */
	private static List<Spot> spread(List<Spot> spots) {
		int step = Math.max(1, (spots.size() + MAX_SHOWN - 1) / MAX_SHOWN);
		var chosen = new ArrayList<Spot>();
		for (int i = 0; i < spots.size(); i += step) {
			chosen.add(spots.get(i));
		}
		return chosen;
	}

	private static double averageLight(SurveySite site, List<Spot> floor) {
		return floor.stream().mapToInt(spot -> site.at(spot).light()).average().orElse(0);
	}

	private enum End { WALLS, SKY, LIMIT, UNKNOWN, FOREIGN_CHARTER }

	private static final class Room {
		private final Set<Spot> space = new LinkedHashSet<>();
		private final Set<Spot> doors = new LinkedHashSet<>();
		private final Set<Spot> beds = new LinkedHashSet<>();
		private final Set<Spot> storage = new LinkedHashSet<>();
		private final Set<Spot> workstations = new LinkedHashSet<>();
		private final Set<String> sorts = new HashSet<>();
		private End end = End.WALLS;
		private Spot endedAt;

		private Room(Spot start) {
			endedAt = start;
		}

		private Room endedBy(End how, Spot where) {
			end = how;
			endedAt = where;
			return this;
		}
	}

	/** Everything found so far across the rooms of one building. */
	private static final class Walk {
		private final SurveySite site;
		private final Spot charter;
		private final Set<Spot> space = new LinkedHashSet<>();
		private final List<Spot> beds = new ArrayList<>();
		private final List<Spot> storage = new ArrayList<>();
		private final List<Spot> workstations = new ArrayList<>();
		private final List<Spot> entrances = new ArrayList<>();
		private final List<Spot> sunkenDoors = new ArrayList<>();
		private final Set<String> sorts = new HashSet<>();

		private Walk(SurveySite site, Spot charter) {
			this.site = site;
			this.charter = charter;
		}

		/** Nearest space first, so the gap it reports is the one closest to the charter. */
		private Room room(Spot start, int limit) {
			var room = new Room(start);
			var queue = new ArrayDeque<Spot>();
			var seen = new HashSet<Spot>();
			queue.add(start);
			seen.add(start);
			while (!queue.isEmpty()) {
				Spot spot = queue.remove();
				Cell cell = site.at(spot);
				switch (cell.matter()) {
					case UNKNOWN -> {
						return room.endedBy(End.UNKNOWN, spot);
					}
					case DOOR -> room.doors.add(spot);
					case BED -> room.beds.add(spot);
					case STORAGE -> room.storage.add(spot);
					case WORKSTATION -> room.workstations.add(spot);
					default -> {
					}
				}
				if (cell.sort() != null) {
					room.sorts.add(cell.sort());
				}
				if (!cell.isRoom()) {
					continue;
				}
				if (cell.openSky()) {
					if (!isUnderChimney(spot)) {
						return room.endedBy(End.SKY, spot);
					}
					if (isShaft(spot)) {
						// Smoke goes up there, and nothing else.
						continue;
					}
				}
				if (cell.matter() == Matter.CHARTER && !spot.equals(charter)) {
					return room.endedBy(End.FOREIGN_CHARTER, spot);
				}
				room.space.add(spot);
				if (room.space.size() > limit) {
					return room.endedBy(End.LIMIT, spot);
				}
				for (int[] side : SIDES) {
					Spot next = spot.offset(side[0], side[1], side[2]);
					if (seen.add(next)) {
						queue.add(next);
					}
				}
			}
			return room;
		}

		/** A flue is walled in for at least two blocks. A hole in a roof is not that deep. */
		private boolean isUnderChimney(Spot spot) {
			int walled = 0;
			for (int up = 0; up <= TALLEST_FLUE && walled < FLUE; up++) {
				Spot at = spot.offset(0, up, 0);
				if (!site.at(at).isRoom()) {
					return false;
				}
				walled = isShaft(at) ? walled + 1 : 0;
			}
			return walled >= FLUE;
		}

		private boolean isShaft(Spot spot) {
			for (int[] side : SIDES) {
				if (side[1] == 0 && site.at(spot.offset(side[0], 0, side[2])).isRoom()) {
					return false;
				}
			}
			return true;
		}

		/** @return false if a room could not be judged because part of it is not loaded */
		private boolean throughInnerDoors(Room first) {
			add(first);
			var doors = new ArrayDeque<>(first.doors);
			var seenDoors = new HashSet<>(first.doors);
			// Shared by all the rooms, so a place with a hundred doors costs no more than one with two.
			int budget = MAX_SPACE;
			while (!doors.isEmpty()) {
				Spot door = doors.remove();
				boolean leadsOut = false;
				for (int[] side : SIDES) {
					Spot beyond = door.offset(side[0], side[1], side[2]);
					if (side[1] != 0 || space.contains(beyond)) {
						continue;
					}
					if (site.at(beyond).matter() == Matter.UNKNOWN) {
						return false;
					}
					if (!site.at(beyond).isRoom()) {
						continue;
					}
					Room room = room(beyond, Math.min(budget, MAX_SPACE - space.size()));
					budget -= room.space.size();
					if (room.end == End.UNKNOWN) {
						return false;
					}
					if (room.end == End.WALLS) {
						add(room);
						room.doors.stream().filter(seenDoors::add).forEach(doors::add);
					} else {
						leadsOut = true;
					}
				}
				if (leadsOut && site.at(door.below()).matter() != Matter.DOOR) {
					entrances.add(door);
				} else if (leadsOut && !seenDoors.contains(door.below())) {
					sunkenDoors.add(door);
				}
			}
			return true;
		}

		private void add(Room room) {
			space.addAll(room.space);
			addNew(beds, room.beds);
			addNew(storage, room.storage);
			addNew(workstations, room.workstations);
			sorts.addAll(room.sorts);
		}

		private static void addNew(List<Spot> to, Collection<Spot> from) {
			from.stream().filter(spot -> !to.contains(spot)).forEach(to::add);
		}
	}

	// ---- Staked plots

	/**
	 * A plot is the smallest rectangle by the charter with stakes at three of its corners or all four.
	 *
	 * @param stakes every free stake near the charter; those of other plots must be left out
	 * @param before what the plot was the last time. It stays so while its own stakes stand, whatever is staked out beside it.
	 */
	public static Survey staked(SurveySite site, Spot charter, Collection<Spot> stakes, @Nullable Box before, BuildingKind kind) {
		int needed = kind.requirements().stream().filter(r -> r.what() == Requirement.Subject.STAKE)
				.mapToInt(Requirement::amount).findFirst().orElse(3);
		List<Spot> own = before == null ? List.of() : stakes.stream().filter(before::contains).toList();
		List<Spot> corners = own.size() >= needed ? own : corners(charter, stakes).orElseGet(() -> connected(charter, stakes));
		if (corners.size() < needed) {
			return Survey.failed(new Shortfall(Requirement.Subject.STAKE.key(), needed, corners.size(), corners));
		}
		Box bounds = Box.around(corners);
		if (bounds.width() > MAX_STAKE_GAP || bounds.depth() > MAX_STAKE_GAP) {
			return Survey.failed(new Shortfall(Shortfall.TOO_LARGE, MAX_STAKE_GAP, Math.max(bounds.width(), bounds.depth()), corners));
		}
		var storage = new ArrayList<Spot>();
		var workstations = new ArrayList<Spot>();
		// A quarry that is already dug deep still has stone further down.
		boolean deep = kind.requirements().stream().anyMatch(r -> r.what() == Requirement.Subject.STONE);
		int soil = 0, water = 0, stone = 0;
		for (int x = bounds.min().x(); x <= bounds.max().x(); x++) {
			for (int z = bounds.min().z(); z <= bounds.max().z(); z++) {
				for (int y = bounds.min().y() - (deep ? Quarry.DEEPEST + 2 : 2); y <= bounds.max().y() + 1; y++) {
					Spot spot = new Spot(x, y, z);
					Matter matter = site.at(spot).matter();
					if (y < bounds.min().y() - 2 && matter != Matter.STONE) {
						continue;
					}
					switch (matter) {
						case UNKNOWN -> {
							return Survey.UNFINISHED;
						}
						case SOIL -> soil++;
						case WATER -> water++;
						case STONE -> stone++;
						case STORAGE -> storage.add(spot);
						case WORKSTATION -> workstations.add(spot);
						default -> {
						}
					}
				}
			}
		}
		var shortfalls = new ArrayList<Shortfall>();
		for (Requirement requirement : kind.requirements()) {
			Shortfall missing = switch (requirement.what()) {
				case STORAGE -> tooFew(requirement, storage.size());
				case SOIL -> tooFew(requirement, soil);
				case WATER -> tooFew(requirement, water);
				case STONE -> tooFew(requirement, stone);
				case WORKSTATION -> tooFew(requirement, workstations.size());
				default -> null;
			};
			if (missing != null) {
				shortfalls.add(missing);
			}
		}
		Box plot = new Box(bounds.min().offset(0, -2, 0), bounds.max().offset(0, 1, 0));
		return new Survey(true, shortfalls, plot, List.of(), storage, workstations, List.of(), soil, 0.5);
	}

	/** So that plots staked out side by side do not run together. */
	private static Optional<List<Spot>> corners(Spot charter, Collection<Spot> stakes) {
		List<Spot> best = null;
		int smallest = Integer.MAX_VALUE;
		for (Spot one : stakes) {
			for (Spot other : stakes) {
				if (one.x() >= other.x() || one.z() == other.z() || Math.abs(one.y() - other.y()) > MAX_STAKE_RISE) {
					continue;
				}
				Box plot = Box.around(List.of(one, other));
				int area = plot.width() * plot.depth();
				if (area >= smallest || plot.width() > MAX_STAKE_GAP || plot.depth() > MAX_STAKE_GAP
						|| !plot.grow(1).contains(new Spot(charter.x(), one.y(), charter.z()))) {
					continue;
				}
				List<Spot> found = stakes.stream().filter(stake -> (stake.x() == one.x() || stake.x() == other.x())
						&& (stake.z() == one.z() || stake.z() == other.z()) && Math.abs(stake.y() - one.y()) <= MAX_STAKE_RISE).toList();
				if (found.size() >= 3) {
					best = found;
					smallest = area;
				}
			}
		}
		return Optional.ofNullable(best);
	}

	/** The stakes that can be reached from the one nearest the charter by hops along x or z. */
	private static List<Spot> connected(Spot charter, Collection<Spot> stakes) {
		var nearest = stakes.stream().min(Comparator.comparingDouble(charter::squaredDistanceTo));
		if (nearest.isEmpty()) {
			return List.of();
		}
		var found = new LinkedHashSet<Spot>();
		var queue = new ArrayDeque<Spot>();
		found.add(nearest.get());
		queue.add(nearest.get());
		while (!queue.isEmpty()) {
			Spot from = queue.remove();
			for (Spot to : stakes) {
				boolean inLine = from.x() == to.x() || from.z() == to.z();
				if (inLine && Math.abs(from.y() - to.y()) <= MAX_STAKE_RISE && from.flatDistanceTo(to) < MAX_STAKE_GAP && found.add(to)) {
					queue.add(to);
				}
			}
		}
		return List.copyOf(found);
	}
}
