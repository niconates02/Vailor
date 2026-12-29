package com.vailor.household.domain.chore;

import com.vailor.household.domain.Base;
import com.vailor.household.domain.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * One standing job, as far as it has been written. A player writes it by showing places one after another;
 * what it is follows from what they show.
 *
 * @param kind null while nothing has been shown yet
 * @param world the dimension its places are in
 * @param from where goods are taken from, and for a larder all its chests
 * @param by the machines or the crafting table
 * @param to where goods are brought
 * @param leave how many of each thing stay where they are
 * @param most how many of each thing there may be where they are brought, or 0 for no end
 * @param recipe what lies where on the crafting table, nine ids with empty ones between
 */
public record Chore(@Nullable Kind kind, String world, List<Place> from, List<Place> by, @Nullable Place to, @Nullable Field field, Filter filter,
		int leave, int most, List<String> recipe) {
	public enum Kind { CARRY, TEND, FARM, STOCK, LARDER }

	/** What came of showing a place. */
	public enum Answer {
		TAKE_FROM, BRING_TO, MACHINE, NOT_THIS_MACHINE, CORNER, OTHER_CORNER, BENCH, NOOK, LARDER_CHEST, NOT_THIS_CHEST,
		/** The rest change nothing. */
		SAME_PLACE, TOO_BIG, TOO_MANY, OTHER_WORLD, NO_USE;

		public boolean isRefusal() {
			return ordinal() >= SAME_PLACE.ordinal();
		}
	}

	public record Shown(Chore chore, Answer answer) {
	}

	/** What is still to be done before an elf can make sense of it. */
	public enum Missing { ANYTHING, TARGET, CHEST, RECIPE, AMOUNT }

	public static final int MOST_MACHINES = 8;
	public static final int MOST_CHESTS = 12;
	public static final int HIGHEST_LIMIT = 9999;
	public static final int GRID = 9;
	public static final Chore BLANK = new Chore(null, "", List.of(), List.of(), null, null, Filter.ANYTHING, 0, 0, List.of());

	public Chore {
		from = List.copyOf(from);
		by = List.copyOf(by);
		recipe = recipe.stream().allMatch(String::isEmpty) ? List.of() : List.copyOf(recipe);
		leave = Math.clamp(leave, 0, HIGHEST_LIMIT);
		most = Math.clamp(most, 0, HIGHEST_LIMIT);
	}

	// ---- Writing it

	public Shown show(Clicked what, Place place, String in) {
		if (kind != null && !world.equals(in)) {
			return refuse(Answer.OTHER_WORLD);
		}
		if (what == Clicked.OTHER && !lacksCorner()) {
			return refuse(Answer.NO_USE);
		}
		if (kind == null) {
			return begin(what, place, in);
		}
		return switch (kind) {
			case CARRY -> showForCarry(what, place);
			case TEND -> showForTend(what, place);
			case FARM -> showForFarm(what, place);
			case STOCK -> showForStock(what, place);
			case LARDER -> what == Clicked.STORE ? toggleChest(place) : refuse(what == Clicked.NOOK ? Answer.SAME_PLACE : Answer.NO_USE);
		};
	}

	/** A field may end in grass or stone: once it has one corner, any ground will do for the other. */
	public boolean lacksCorner() {
		return kind == Kind.FARM && field.first().equals(field.second());
	}

	private Shown begin(Clicked what, Place place, String in) {
		return switch (what) {
			case STORE, MACHINE -> new Shown(new Chore(Kind.CARRY, in, List.of(place), by, null, null, filter, leave, most, recipe), Answer.TAKE_FROM);
			case FIELD -> new Shown(new Chore(Kind.FARM, in, from, by, null, new Field(place.spot(), place.spot()), filter, leave, most, recipe), Answer.CORNER);
			case BENCH -> new Shown(new Chore(Kind.STOCK, in, from, List.of(place), null, null, filter, leave, most, recipe), Answer.BENCH);
			case NOOK -> new Shown(new Chore(Kind.LARDER, in, from, by, place, null, filter, leave, most, recipe), Answer.NOOK);
			case OTHER -> refuse(Answer.NO_USE);
		};
	}

	private Shown showForCarry(Clicked what, Place place) {
		Place source = from.getFirst();
		return switch (what) {
			case STORE, NOOK, MACHINE -> {
				if (source.isAt(place)) {
					yield refuse(Answer.SAME_PLACE);
				}
				// Whoever shows a chest and then a furnace wants the furnace kept going.
				yield what == Clicked.MACHINE && to == null ? new Shown(with(Kind.TEND).by(List.of(place)), Answer.MACHINE)
						: new Shown(to(place), Answer.BRING_TO);
			}
			case FIELD, BENCH, OTHER -> refuse(Answer.NO_USE);
		};
	}

	private Shown showForTend(Clicked what, Place place) {
		return switch (what) {
			case STORE, NOOK -> new Shown(to(place), Answer.BRING_TO);
			case MACHINE -> {
				if (by.stream().anyMatch(place::isAt)) {
					yield by.size() == 1 ? refuse(Answer.SAME_PLACE) : new Shown(by(without(by, place)), Answer.NOT_THIS_MACHINE);
				}
				yield by.size() >= MOST_MACHINES ? refuse(Answer.TOO_MANY) : new Shown(by(and(by, place)), Answer.MACHINE);
			}
			case FIELD, BENCH, OTHER -> refuse(Answer.NO_USE);
		};
	}

	private Shown showForFarm(Clicked what, Place place) {
		return switch (what) {
			case FIELD, OTHER -> {
				var bigger = new Field(field.first(), place.spot());
				yield bigger.isTooBig() ? refuse(Answer.TOO_BIG)
						: new Shown(new Chore(kind, world, from, by, to, bigger, filter, leave, most, recipe), Answer.OTHER_CORNER);
			}
			case STORE, NOOK -> new Shown(to(place), Answer.BRING_TO);
			case MACHINE, BENCH -> refuse(Answer.NO_USE);
		};
	}

	private Shown showForStock(Clicked what, Place place) {
		return switch (what) {
			case BENCH -> new Shown(by(List.of(place)), Answer.BENCH);
			case STORE, NOOK -> new Shown(to(place), Answer.BRING_TO);
			case MACHINE, FIELD, OTHER -> refuse(Answer.NO_USE);
		};
	}

	private Shown toggleChest(Place place) {
		if (from.stream().anyMatch(place::isAt)) {
			return new Shown(from(without(from, place)), Answer.NOT_THIS_CHEST);
		}
		return from.size() >= MOST_CHESTS ? refuse(Answer.TOO_MANY) : new Shown(from(and(from, place)), Answer.LARDER_CHEST);
	}

	private Shown refuse(Answer why) {
		return new Shown(this, why);
	}

	private static List<Place> and(List<Place> places, Place more) {
		var all = new ArrayList<>(places);
		all.add(more);
		return all;
	}

	private static List<Place> without(List<Place> places, Place gone) {
		return places.stream().filter(place -> !place.isAt(gone)).toList();
	}

	private Chore with(Kind other) {
		return new Chore(other, world, from, by, to, field, filter, leave, most, recipe);
	}

	private Chore from(List<Place> places) {
		return new Chore(kind, world, places, by, to, field, filter, leave, most, recipe);
	}

	private Chore by(List<Place> places) {
		return new Chore(kind, world, from, places, to, field, filter, leave, most, recipe);
	}

	private Chore to(Place place) {
		return new Chore(kind, world, from, by, place, field, filter, leave, most, recipe);
	}

	public Chore with(Filter other) {
		return new Chore(kind, world, from, by, to, field, other, leave, most, recipe);
	}

	public Chore withLimits(int leaves, int brings) {
		return new Chore(kind, world, from, by, to, field, filter, leaves, brings, recipe);
	}

	public Chore withRecipe(List<String> grid) {
		return new Chore(kind, world, from, by, to, field, filter, leave, most, grid);
	}

	// ---- Reading it

	/** The first thing still missing, or null if it can be done. */
	public @Nullable Missing missing() {
		if (kind == null) {
			return Missing.ANYTHING;
		}
		return switch (kind) {
			case CARRY -> to == null ? Missing.TARGET : null;
			case TEND -> null;
			case FARM -> to == null ? Missing.TARGET : null;
			case STOCK -> recipe.isEmpty() ? Missing.RECIPE : most == 0 ? Missing.AMOUNT : null;
			case LARDER -> from.isEmpty() ? Missing.CHEST : null;
		};
	}

	public boolean isComplete() {
		return missing() == null;
	}

	/** Where finished goods go. A machine's go back to where its goods come from unless another place was shown. */
	public @Nullable Place target() {
		return to == null && kind == Kind.TEND ? from.getFirst() : to;
	}

	/** Every place it names, the corners of a field included. */
	public List<Spot> spots() {
		Stream<Spot> places = Stream.concat(Stream.concat(from.stream(), by.stream()), Stream.ofNullable(to)).map(Place::spot);
		return Stream.concat(places, field == null ? Stream.empty() : Stream.of(field.first(), field.second())).distinct().toList();
	}

	/** The first place too far from a nook for an elf that lives there. */
	public @Nullable Spot tooFarFrom(Base base) {
		return spots().stream().filter(spot -> !base.contains(spot)).findFirst().orElse(null);
	}
}
