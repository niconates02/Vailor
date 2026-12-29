package com.vailor.kingdom.domain.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.style.Grade.Judgement;
import com.vailor.kingdom.domain.style.Grade.Step;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GradeTest {
	private static final Set<String> HOUSES = Set.of("home", "guard_post", "storehouse", "bakery", "kitchen", "smithy", "builders_yard", "shop", "barracks");
	private static final int LOOKS_PER_BLOCK = 20;

	@Test
	void everyMedievalHouseIsAHouseOrBetter() {
		BuiltTown town = BuiltTown.read("art/medieval-town.txt");
		var houses = new ArrayList<>(HOUSES);
		houses.add("second home");
		for (String kind : houses) {
			Facts facts = town.facts(town.charters().get(kind));
			Judgement found = Grade.judge(facts);
			assertTrue(found.grade().compareTo(Grade.HOUSE) >= 0, kind + " is a " + found + " by " + facts);
		}
	}

	@Test
	void everyPlainBoxIsAHovel() {
		BuiltTown town = BuiltTown.read("art/photo-commands.txt");
		for (String kind : HOUSES) {
			Facts facts = town.facts(town.charters().get(kind));
			Judgement found = Grade.judge(facts);
			assertEquals(Grade.HOVEL, found.grade(), kind + " is a " + found + " by " + facts);
			assertEquals(2, found.next().size(), "steps told for " + kind);
		}
	}

	/** Smooth and cut sandstone under a flat roof of birch, pillars at the corners, small windows on three sides. */
	@Test
	void aDesertHouseReachesTheTop() {
		BuiltTown town = BuiltTown.of(List.of("fill 0 -61 0 8 -56 8 minecraft:sandstone hollow", "fill 0 -61 0 8 -60 8 minecraft:cut_sandstone hollow", "fill 1 -60 1 7 -57 7 minecraft:air",
				"fill 0 -60 0 0 -57 0 minecraft:quartz_pillar", "fill 8 -60 0 8 -57 0 minecraft:quartz_pillar", "fill 0 -60 8 0 -57 8 minecraft:quartz_pillar",
				"fill 8 -60 8 8 -57 8 minecraft:quartz_pillar", "fill 0 -57 1 0 -57 7 minecraft:orange_terracotta", "fill 8 -57 1 8 -57 7 minecraft:orange_terracotta",
				"fill 1 -56 1 7 -56 7 minecraft:birch_planks", "setblock 0 -59 3 minecraft:glass_pane", "setblock 0 -59 5 minecraft:glass_pane", "setblock 8 -59 3 minecraft:glass_pane",
				"setblock 8 -59 5 minecraft:glass_pane", "setblock 3 -59 8 minecraft:glass_pane", "setblock 5 -59 8 minecraft:glass_pane", "setblock 4 -60 0 minecraft:birch_door",
				"setblock 4 -59 0 minecraft:birch_door", "setblock 4 -57 4 minecraft:lantern", "setblock 1 -60 7 minecraft:decorated_pot", "setblock 2 -60 7 minecraft:barrel",
				"setblock 4 -60 4 minecraft:orange_carpet", "setblock 7 -60 7 minecraft:crafting_table", "setblock 7 -60 1 minecraft:potted_cactus"));
		assertTop(town);
	}

	/** Brick and white concrete, walls of glass on three sides, a flat dark roof. */
	@Test
	void aModernHouseReachesTheTop() {
		BuiltTown town = BuiltTown.of(List.of("fill 0 -61 0 8 -56 8 minecraft:bricks hollow", "fill 0 -60 0 8 -60 8 minecraft:white_concrete", "fill 1 -60 1 7 -57 7 minecraft:air",
				"fill 0 -60 0 0 -57 0 minecraft:gray_concrete", "fill 8 -60 0 8 -57 0 minecraft:gray_concrete", "fill 0 -60 8 0 -57 8 minecraft:gray_concrete",
				"fill 8 -60 8 8 -57 8 minecraft:gray_concrete", "fill 1 -56 1 7 -56 7 minecraft:black_concrete", "fill 0 -59 2 0 -58 6 minecraft:glass", "fill 8 -59 2 8 -58 6 minecraft:glass",
				"fill 2 -59 8 6 -58 8 minecraft:glass", "setblock 4 -60 0 minecraft:iron_door", "setblock 4 -59 0 minecraft:iron_door", "setblock 4 -57 4 minecraft:lantern",
				"setblock 1 -60 7 minecraft:bookshelf", "setblock 2 -60 7 minecraft:chest", "setblock 4 -60 4 minecraft:white_carpet", "setblock 7 -60 7 minecraft:smoker",
				"setblock 7 -60 1 minecraft:potted_fern"));
		assertTop(town);
	}

	private static void assertTop(BuiltTown town) {
		Facts facts = town.facts(new Spot(3, -59, 3));
		assertEquals(Grade.FINE_HOUSE, Grade.judge(facts).grade(), Grade.judge(facts) + " by " + facts);
	}

	private static final List<String> BOX = List.of("fill 0 -61 0 8 -56 8 minecraft:oak_planks hollow", "setblock 4 -60 0 minecraft:oak_door", "setblock 4 -59 0 minecraft:oak_door",
			"setblock 1 -60 1 minecraft:torch");
	/** What a player would build for each piece of advice. */
	private static final Map<Step, List<String>> WORK = Map.of(
			Step.FRAME, List.of("fill 0 -60 0 0 -57 0 minecraft:oak_log", "fill 8 -60 0 8 -57 0 minecraft:oak_log", "fill 0 -60 8 0 -57 8 minecraft:oak_log", "fill 8 -60 8 8 -57 8 minecraft:oak_log"),
			Step.WINDOWS, List.of("setblock 0 -59 3 minecraft:glass_pane", "setblock 0 -59 5 minecraft:glass_pane", "setblock 8 -59 3 minecraft:glass_pane", "setblock 8 -59 5 minecraft:glass_pane",
					"setblock 3 -59 8 minecraft:glass_pane", "setblock 5 -59 8 minecraft:glass_pane", "setblock 2 -59 0 minecraft:glass_pane"),
			Step.ROOF, List.of("fill 0 -55 0 8 -55 1 minecraft:spruce_stairs", "fill 0 -55 7 8 -55 8 minecraft:spruce_stairs", "fill 0 -54 2 8 -54 3 minecraft:spruce_stairs",
					"fill 0 -54 5 8 -54 6 minecraft:spruce_stairs", "fill 0 -53 4 8 -53 4 minecraft:spruce_slab"),
			Step.FOOTING, List.of("fill 0 -60 1 0 -60 7 minecraft:cobblestone", "fill 8 -60 1 8 -60 7 minecraft:cobblestone", "fill 1 -60 8 7 -60 8 minecraft:cobblestone",
					"fill 1 -60 0 3 -60 0 minecraft:cobblestone", "fill 5 -60 0 7 -60 0 minecraft:cobblestone"),
			Step.WALLS, List.of("fill 0 -58 1 0 -58 7 minecraft:white_terracotta", "fill 8 -58 1 8 -58 7 minecraft:white_terracotta", "fill 1 -57 0 7 -57 0 minecraft:birch_planks",
					"fill 1 -57 8 7 -57 8 minecraft:birch_planks"),
			Step.FURNITURE, List.of("setblock 1 -60 7 minecraft:barrel", "setblock 2 -60 7 minecraft:bookshelf", "setblock 7 -60 7 minecraft:crafting_table", "setblock 4 -60 4 minecraft:red_carpet",
					"setblock 7 -60 1 minecraft:decorated_pot", "setblock 7 -60 2 minecraft:potted_poppy"),
			Step.LIGHT, List.of("setblock 3 -57 3 minecraft:lantern", "setblock 6 -57 6 minecraft:lantern"));

	private static Facts built(List<String> commands) {
		return BuiltTown.of(commands).facts(new Spot(3, -59, 3));
	}

	private static Step step(String key) {
		return Arrays.stream(Step.values()).filter(step -> step.key().equals(key)).findFirst().orElseThrow();
	}

	/** The order a player might choose, with real blocks. Each stage shows, and none is skipped. */
	@Test
	void aBoxClimbsGradeByGrade() {
		climb(List.of(List.of(Step.FRAME), List.of(Step.WINDOWS), List.of(Step.ROOF), List.of(Step.FOOTING, Step.WALLS), List.of(Step.FURNITURE, Step.LIGHT)));
	}

	/** The same box, by someone who always builds the first thing the screen suggests. */
	@Test
	void buildingWhatIsAdvisedClimbsGradeByGrade() {
		var commands = new ArrayList<>(BOX);
		var order = new ArrayList<List<Step>>();
		for (Judgement now = Grade.judge(built(commands)); !now.next().isEmpty(); now = Grade.judge(built(commands))) {
			Step next = step(now.next().getFirst());
			assertTrue(!order.contains(List.of(next)), next + " was built and is advised again, after " + order);
			order.add(List.of(next));
			commands.addAll(WORK.get(next));
		}
		climb(order);
	}

	private static void climb(List<List<Step>> order) {
		var commands = new ArrayList<>(BOX);
		var seen = new ArrayList<Grade>();
		Facts facts = built(commands);
		Judgement before = Grade.judge(facts);
		assertEquals(Grade.HOVEL, before.grade());
		seen.add(before.grade());
		for (List<Step> stage : order) {
			assertAdviceIsBest(facts, before);
			for (Step step : stage) {
				commands.addAll(WORK.get(step));
				facts = built(commands);
				Judgement after = Grade.judge(facts);
				assertTrue(after.score() > before.score(), step + " did not help: " + before + ", then " + after);
				assertTrue(after.grade().ordinal() - before.grade().ordinal() <= 1, step + " jumps from " + before + " to " + after);
				if (after.grade() != before.grade()) {
					seen.add(after.grade());
				}
				before = after;
			}
		}
		assertEquals(List.of(Grade.values()), seen, "grades passed through by " + order);
	}

	/** Nothing that is not suggested would raise the score more than either thing that is. */
	private static void assertAdviceIsBest(Facts facts, Judgement now) {
		for (String advised : now.next()) {
			double gain = Grade.judge(after(facts, step(advised))).score() - now.score();
			assertTrue(gain > 0, advised + " would not raise " + now);
			for (Step other : Step.values()) {
				double otherGain = Grade.judge(after(facts, other)).score() - now.score();
				assertTrue(now.next().contains(other.key()) || otherGain <= gain + 1e-9, other + " would raise it by " + otherGain + ", " + advised + " only by " + gain);
			}
		}
	}

	/** Whoever does what is told, two things at a time, ends with a fine house and nothing left to do. */
	@Test
	void followingTheAdviceLeadsToTheTop() {
		var facts = new Facts(16, 0, 80, 0, Map.of("oak", 1.0), 25, 0, false, 0, 0, false, 25, 1, 5);
		Judgement found = Grade.judge(facts);
		assertEquals(Grade.HOVEL, found.grade());
		Grade before = found.grade();
		for (int i = 0; i < Step.values().length && !found.next().isEmpty(); i++) {
			String advice = found.next().getFirst();
			facts = after(facts, step(advice));
			Judgement next = Grade.judge(facts);
			assertTrue(next.score() > found.score(), found.next() + " did not help");
			assertTrue(next.grade().compareTo(before) >= 0);
			before = next.grade();
			found = next;
		}
		assertEquals(List.of(), found.next());
		assertEquals(Grade.FINE_HOUSE, found.grade());
		assertEquals(1, found.score(), 1e-9);
	}

	private static Facts after(Facts f, Step done) {
		return switch (done) {
			case FRAME -> new Facts(f.corners(), f.corners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.slopes(), f.ownRoof(), f.windows(), f.windowSides(), f.footing(), f.floor(), f.sorts(), f.light());
			case WALLS -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), Map.of("oak", 0.5, "daub", 0.3, "stone", 0.2), f.roof(), f.slopes(), f.ownRoof(), f.windows(), f.windowSides(), f.footing(), f.floor(), f.sorts(), f.light());
			case ROOF -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.roof(), true, f.windows(), f.windowSides(), f.footing(), f.floor(), f.sorts(), f.light());
			case WINDOWS -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.slopes(), f.ownRoof(), 8, 3, f.footing(), f.floor(), f.sorts(), f.light());
			case FOOTING -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.slopes(), f.ownRoof(), f.windows(), f.windowSides(), true, f.floor(), f.sorts(), f.light());
			case FURNITURE -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.slopes(), f.ownRoof(), f.windows(), f.windowSides(), f.footing(), f.floor(), 6, f.light());
			case LIGHT -> new Facts(f.corners(), f.framedCorners(), f.walls(), f.posts(), f.wallMaterials(), f.roof(), f.slopes(), f.ownRoof(), f.windows(), f.windowSides(), f.footing(), f.floor(), f.sorts(), 12);
		};
	}

	/** The attic is sealed, so nobody who walks through the house sees the roof from inside. */
	@Test
	void aRoofOverAClosedAtticCounts() {
		BuiltTown town = BuiltTown.of(List.of("fill 0 -61 0 8 -56 8 minecraft:oak_planks hollow", "fill 0 -55 0 8 -55 1 minecraft:spruce_stairs", "fill 0 -55 7 8 -55 8 minecraft:spruce_stairs",
				"fill 0 -54 2 8 -54 3 minecraft:spruce_stairs", "fill 0 -54 5 8 -54 6 minecraft:spruce_stairs", "fill 0 -53 4 8 -53 4 minecraft:spruce_slab"));
		Facts facts = town.facts(new Spot(3, -59, 3));
		assertEquals(49, facts.roof());
		assertEquals(49, facts.slopes());
		assertTrue(facts.ownRoof());
	}

	@Test
	void judgingLooksAtNoMoreThanItMust() {
		var space = new HashSet<Spot>();
		for (int i = 0; i < 4096; i++) {
			space.add(new Spot(i & 15, i >> 8, i >> 4 & 15));
		}
		int[] looks = new int[1];
		Facts.of(space, spot -> {
			looks[0]++;
			return null;
		}, 256, 0, 0);
		assertTrue(looks[0] < space.size() * 2, looks[0] + " looks at a hall of " + space.size());
		// Nothing but edge: a passage one block wide and high.
		space.clear();
		for (int i = 0; i < 4096; i++) {
			space.add(new Spot(i, 0, 0));
		}
		looks[0] = 0;
		Facts.of(space, spot -> {
			looks[0]++;
			return null;
		}, 4096, 0, 0);
		assertTrue(looks[0] < space.size() * LOOKS_PER_BLOCK, looks[0] + " looks at a passage of " + space.size());
	}

	@Test
	void savedKeysAreUnderstood() {
		for (Grade grade : Grade.values()) {
			assertEquals(grade, Grade.of(grade.key()));
		}
		assertEquals(Grade.HOVEL, Grade.of("palace"));
	}

	/** A beam overhead and a wall between two rooms are not what the house shows its neighbours. */
	@Test
	void onlyTheOutsideCounts() {
		BuiltTown plain = BuiltTown.of(List.of("fill 0 -61 0 8 -56 8 minecraft:oak_planks hollow"));
		BuiltTown beamed = BuiltTown.of(List.of("fill 0 -61 0 8 -56 8 minecraft:oak_planks hollow", "fill 1 -58 4 7 -58 4 minecraft:spruce_log", "fill 4 -60 2 4 -58 2 minecraft:stone_bricks"));
		Facts one = plain.facts(new Spot(3, -59, 3)), other = beamed.facts(new Spot(3, -59, 3));
		assertEquals(0, other.posts());
		assertEquals(one.wallMaterials(), other.wallMaterials());
		assertEquals(one.corners(), other.corners());
		assertEquals(0, one.framedCorners());
	}
}
