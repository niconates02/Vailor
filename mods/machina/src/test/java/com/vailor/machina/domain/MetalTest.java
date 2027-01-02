package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.metal.Alloy;
import com.vailor.machina.domain.metal.Bloomery;
import com.vailor.machina.domain.metal.Blow;
import com.vailor.machina.domain.metal.Gear;
import com.vailor.machina.domain.metal.Heat;
import com.vailor.machina.domain.metal.MetalBook;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Tower;
import com.vailor.machina.domain.metal.TowerPlan;
import com.vailor.machina.domain.metal.Trait;
import com.vailor.machina.domain.metal.Momentum;
import com.vailor.machina.domain.metal.Washing;
import com.vailor.machina.domain.metal.Worth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MetalTest {
	private static final MetalBook BOOK = Metallurgy.BOOK;
	/** A table as a later slice may have it: an alloy of an alloy, a gem, a dust and netherite. */
	private static final MetalBook LATER = new MetalBook(
			List.of(metal("copper", 1085), metal("tin", 232), metal("iron", 1538), metal("netherite", 2200),
					new Substance("diamond", Substance.Kind.GEM, 0, "minecraft", "diamond", false, "-", 0x4AEDD9),
					new Substance("redstone", Substance.Kind.DUST, 0, "minecraft", "redstone", false, "-", 0xFF0000)),
			List.of(new Alloy("bronze", 950, Map.of("copper", 3, "tin", 1), 0),
					new Alloy("black", 1600, Map.of("bronze", 3, "netherite", 1), 0),
					new Alloy("bright", 1700, Map.of("black", 1, "diamond", 1), 0),
					new Alloy("signal", 1500, Map.of("iron", 3, "redstone", 1), 0)));

	private static Substance metal(String id, int meltsAt) {
		return new Substance(id, Substance.Kind.METAL, meltsAt, "minecraft", id, false, "-", 0x808080);
	}

	private static Mix mix(Object... parts) {
		Mix mix = Mix.EMPTY;
		for (int i = 0; i < parts.length; i += 2) {
			mix = mix.plus(Mix.of((String) parts[i], (int) parts[i + 1] * Worth.INGOT));
		}
		return mix;
	}

	@Test
	void threeCopperAndOneTinAreBronze() {
		MetalBook.Clean bronze = BOOK.clean(mix("copper", 3, "tin", 1)).orElseThrow();
		assertEquals("bronze", bronze.id());
		assertTrue(bronze.alloy());
		assertEquals("bronze", BOOK.clean(mix("copper", 6, "tin", 2)).orElseThrow().id());
		assertTrue(BOOK.clean(mix("copper", 2, "tin", 1)).isEmpty());
		assertFalse(BOOK.clean(mix("copper", 2)).orElseThrow().alloy());
		assertTrue(BOOK.clean(Mix.EMPTY).isEmpty());
	}

	@Test
	void everyAlloyDividesIntoNuggetsAndIsFoundAgain() {
		for (MetalBook book : List.of(BOOK, LATER)) {
			for (Alloy alloy : book.alloys()) {
				Mix nugget = book.made(alloy.id(), Worth.NUGGET);
				assertEquals(Worth.NUGGET, nugget.total(), alloy.id());
				assertEquals(alloy.id(), book.clean(nugget).orElseThrow().id());
			}
		}
	}

	@Test
	void anAlloyOfAnAlloyComesFromEitherWay() {
		Mix fromBronze = LATER.made("bronze", 3 * Worth.INGOT).plus(mix("netherite", 1));
		assertEquals("black", LATER.clean(fromBronze).orElseThrow().id());
		assertEquals(1600, LATER.meltsAt(fromBronze));
		Mix bright = fromBronze.plus(mix("diamond", 4));
		assertEquals("bright", LATER.clean(bright).orElseThrow().id());
	}

	@Test
	void gemsAndDustsWait() {
		assertTrue(LATER.waits(mix("diamond", 1)));
		assertFalse(LATER.waits(mix("diamond", 1, "iron", 1)));
		assertTrue(LATER.clean(mix("redstone", 1)).isEmpty(), "a dust alone is no metal");
		assertEquals("signal", LATER.clean(mix("iron", 3, "redstone", 1)).orElseThrow().id());
	}

	@Test
	void tellsWhatIsMissing() {
		MetalBook.Advice one = BOOK.advice(mix("copper", 1), Worth.INGOT, Worth.BLOCK).getFirst();
		assertTrue(one.missing().total() > 0);
		assertEquals(mix("copper", 1), advice(mix("copper", 2, "tin", 1), "bronze"));
		assertEquals(mix("copper", 2, "tin", 1), advice(mix("copper", 4, "tin", 1), "bronze"));
		assertEquals(mix("tin", 1), advice(mix("copper", 3), "bronze"));
		assertTrue(BOOK.advice(mix("copper", 1, "iron", 1), Worth.INGOT, Worth.BLOCK).isEmpty(), "copper and iron are nothing");
		assertTrue(BOOK.advice(mix("tin", 3), Worth.INGOT, Worth.BLOCK).isEmpty(), "bronze of three tin would not fit");
		assertEquals(Mix.EMPTY, advice(mix("copper", 3, "tin", 1), "bronze"));
	}

	private static Mix advice(Mix mix, String alloy) {
		return BOOK.advice(mix, Worth.INGOT, Worth.BLOCK).stream().filter(a -> a.alloy().equals(alloy)).findFirst().orElseThrow().missing();
	}

	@Test
	void aMuddledMeltKeepsADullColor() {
		int color = BOOK.color(Mix.of("copper", 5000).plus(Mix.of("iron", 184)));
		for (int shift = 0; shift <= 16; shift += 8) {
			int one = color >> shift & 255;
			assertTrue(one > 20 && one < 200, Integer.toHexString(color));
		}
		assertEquals(0, color >>> 24);
		assertEquals(1538, BOOK.meltsAt(mix("copper", 1, "iron", 1)));
	}

	@Test
	void refusesBadTables() {
		assertThrows(IllegalArgumentException.class,
				() -> new MetalBook(List.of(metal("tin", 1)), List.of(new Alloy("x", 1, Map.of("tin", 1, "nothing", 1), 0))));
		assertThrows(IllegalArgumentException.class,
				() -> new MetalBook(List.of(metal("tin", 1), metal("iron", 1)), List.of(new Alloy("x", 1, Map.of("tin", 2, "iron", 1), 0))),
				"thirds do not divide into grains");
	}

	@Test
	void firesReachWhatTheyShould() {
		assertTrue(Heat.Fire.MAGMA.reaches(0) > 232 && Heat.Fire.MAGMA.reaches(2) < 893, "magma melts tin only");
		for (Alloy alloy : BOOK.alloys()) {
			int needed = BOOK.meltsAt(BOOK.made(alloy.id(), Worth.INGOT));
			if (BOOK.holds(alloy.id(), "netherite")) {
				assertTrue(needed > Heat.Fire.FLAME.reaches(1) && needed > Heat.Fire.SOUL_FLAME.reaches(1), alloy.id() + " needs great heat");
				assertTrue(needed < Heat.Fire.SOUL_FLAME.reaches(2), alloy.id() + " must melt at all");
			} else {
				assertTrue(needed < Heat.Fire.FLAME.reaches(BOOK.holds(alloy.id(), "steel") ? 2 : BOOK.holds(alloy.id(), "iron") ? 1 : 0), alloy.id());
			}
		}
		assertTrue(Heat.Fire.FLAME.reaches(0) > 1085 && Heat.Fire.FLAME.reaches(0) < 1455, "iron and nickel need bellows");
		assertTrue(Heat.Fire.FLAME.reaches(2) > 1538);
		assertTrue(Heat.Fire.FLAME.reaches(2) > 1850 && Heat.Fire.FLAME.reaches(2) < 1950, "only soul fire makes gilded netherite");
		assertTrue(Heat.Fire.SOUL_FLAME.reaches(2) <= 2000 && Heat.MOST >= 2500, "there is a level left for netherite");
		Heat heat = new Heat();
		for (int i = 0; i < 200; i++) {
			heat.towards(1100);
		}
		assertEquals(1100, heat.degrees());
		heat.towards(Heat.COLD);
		assertEquals(1098, heat.degrees());
	}

	@Test
	void aBloomeryIsLaidByTurns() {
		assertTrue(Bloomery.takesCharcoal(0, 0));
		assertFalse(Bloomery.takesOre(0, 0));
		assertFalse(Bloomery.takesCharcoal(1, 1));
		assertTrue(Bloomery.takesOre(1, 1));
		assertFalse(Bloomery.takesOre(1, 2));
		assertFalse(Bloomery.takesCharcoal(4, 8));
		assertEquals(new Bloomery.Yield(9, 3, 8), Bloomery.yield(8));
		assertEquals(new Bloomery.Yield(1, 1, 1), Bloomery.yield(1));
		assertEquals(8, Bloomery.layers(4, 8));
		assertEquals(3, Bloomery.layers(2, 2));
	}

	private static Gear gear(String id) {
		return Metallurgy.GEAR.stream().filter(g -> g.id().equals(id)).findFirst().orElseThrow();
	}

	private static float[] wear(Gear gear) {
		return new float[] {gear.armor().get(0), gear.armor().get(1), gear.armor().get(2), gear.armor().get(3)};
	}

	/** Vanilla: stone 131, 4, 1. Iron 250, 6, 2. Diamond 1561, 8, 3 and armor 3, 6, 8, 3 with 2 of toughness. Netherite 2031, 9, 4. */
	@Test
	void gearKeepsItsPlace() {
		Gear bronze = gear("bronze");
		assertTrue(bronze.tool().speed() > 4 && bronze.tool().speed() < 6, "bronze digs between stone and iron");
		assertTrue(bronze.tool().damage() > 1 && bronze.tool().damage() < 2);
		assertTrue(bronze.tool().durability() > 250);
		for (Gear gear : Metallurgy.GEAR) {
			boolean netherite = BOOK.holds(gear.id(), "netherite");
			float[] diamond = {3, 6, 8, 3};
			float sum = 0;
			for (int i = 0; i < 4; i++) {
				assertTrue(wear(gear)[i] <= diamond[i]);
				sum += wear(gear)[i];
			}
			assertTrue(sum <= 20 && gear.worn().toughness() <= 3, gear.id());
			if (!netherite) {
				assertTrue(sum < 20 && gear.worn().toughness() < 2, gear.id() + " must not protect like diamond");
				assertTrue(gear.tool().durability() < 1561 && gear.tool().speed() <= 8 && gear.tool().damage() < 3, gear.id() + " comes near diamond");
			}
			assertEquals(netherite, gear.level().equals("netherite"), gear.id());
			int beaten = (gear.tool().durability() > 2031 ? 1 : 0) + (gear.tool().speed() > 9 ? 1 : 0) + (gear.tool().damage() > 4 ? 1 : 0)
					+ (gear.tool().enchant() > 15 || gear.worn().enchant() > 15 ? 1 : 0) + (gear.worn().durability() > 37 ? 1 : 0)
					+ (gear.worn().knockback() > 0.1F ? 1 : 0);
			assertTrue(beaten <= 1, gear.id() + " beats netherite at more than one thing");
		}
	}

	@Test
	void silverShortensButNeverEndsWhatIsForever() {
		assertEquals(100, Trait.shortened(100, 0));
		assertEquals(40, Trait.shortened(100, 4));
		assertEquals(-1, Trait.shortened(-1, 4));
		assertTrue(Trait.shortened(1, 4) >= 1);
	}

	@Test
	void tellsOfAlloysAsPieces() {
		Mix mix = BOOK.made("bronze", Worth.INGOT).plus(mix("netherite", 1));
		MetalBook.Advice advice = BOOK.advice(mix, Worth.INGOT, Worth.BLOCK).stream().filter(a -> a.alloy().equals("netherite_bronze")).findFirst().orElseThrow();
		assertEquals(Map.of("bronze", 2 * Worth.INGOT), advice.pieces());
		assertEquals(Map.of("bronze", 3 * Worth.INGOT), BOOK.advice(mix("netherite", 1), Worth.INGOT, Worth.BLOCK).stream()
				.filter(a -> a.alloy().equals("netherite_bronze")).findFirst().orElseThrow().pieces());
		for (Alloy alloy : BOOK.alloys()) {
			for (MetalBook.Advice one : BOOK.advice(BOOK.made(alloy.id(), Worth.INGOT), Worth.INGOT, Worth.BLOCK)) {
				Mix told = Mix.EMPTY;
				for (var piece : one.pieces().entrySet()) {
					told = told.plus(BOOK.made(piece.getKey(), piece.getValue()));
				}
				assertEquals(one.missing(), told, one.alloy() + " told as pieces");
			}
		}
	}

	@Test
	void redCopperWarmsUpAndCoolsDown() {
		Momentum momentum = new Momentum();
		double last = 0;
		for (int i = 0; i < Momentum.TICKS_TO_MOST; i++) {
			momentum.tick(true);
			assertTrue(momentum.bonus() >= last);
			last = momentum.bonus();
		}
		assertEquals(Momentum.MOST, last, 1e-9);
		momentum.tick(true);
		assertEquals(Momentum.MOST, momentum.bonus(), 1e-9);
		for (int i = 0; i < Momentum.PAUSE; i++) {
			momentum.tick(false);
		}
		assertEquals(Momentum.MOST, momentum.bonus(), 1e-9, "a short pause does no harm");
		momentum.tick(false);
		assertTrue(momentum.atRest() && momentum.bonus() == 0);
	}

	/** Gear of it takes a third more netherite than the game's own armor, but no diamonds and no template. */
	@Test
	void oneNetheriteMakesFourIngotsOfAnyAlloy() {
		for (Alloy alloy : BOOK.alloys()) {
			if (BOOK.holds(alloy.id(), "netherite")) {
				assertEquals(Worth.INGOT / 4, BOOK.made(alloy.id(), Worth.INGOT).of("netherite"), alloy.id());
			}
		}
	}

	@Test
	void noAlloyOfNetheriteIsSimplyWorseThanAnother() {
		List<Gear> dear = Metallurgy.GEAR.stream().filter(gear -> BOOK.holds(gear.id(), "netherite")).toList();
		assertEquals(4, dear.size());
		for (Gear one : dear) {
			for (Gear other : dear) {
				assertTrue(one == other || strengths(one).entrySet().stream().anyMatch(s -> s.getValue() > strengths(other).get(s.getKey())),
						one.id() + " has nothing over " + other.id());
			}
		}
	}

	private static Map<String, Double> strengths(Gear gear) {
		return Map.of("lasts", (double) gear.tool().durability(), "digs", (double) gear.tool().speed(), "hurts", (double) gear.tool().damage(),
				"takes enchantments", (double) gear.tool().enchant(), "guards", (double) gear.armor().stream().limit(4).mapToInt(Integer::intValue).sum(),
				"tough", (double) gear.worn().toughness(), "bites", (double) gear.trait().bite());
	}

	/** Stone of hardness 1.5 breaks at a touch from a speed of 45. The game asks Efficiency V and a beacon for that. */
	@Test
	void warmRedCopperNeedsABeaconToo() {
		Gear copper = Metallurgy.GEAR.stream().filter(gear -> gear.trait() == Trait.MOMENTUM).findFirst().orElseThrow();
		double efficiencyFive = 5 * 5 + 1;
		assertTrue(copper.tool().speed() + efficiencyFive + Momentum.MOST < 45);
	}

	@Test
	void traitsCount() {
		assertEquals(3, Trait.moreExperience(5));
		assertEquals(1, Trait.moreExperience(1));
		assertEquals(0, Trait.moreExperience(0));
		assertTrue(Trait.BANE.bite() > Trait.SILVER.bite() && Trait.LUCK.bite() == 0);
	}

	/** A tower of so many layers with a mouth on it, in letters of the places that differ. */
	private static TowerPlan tower(int height, Map<TowerPlan.Place, TowerPlan.What> other) {
		return TowerPlan.look(place -> {
			if (other.containsKey(place)) {
				return other.get(place);
			}
			boolean middle = place.across() == 0 && place.deep() == 1;
			return place.up() >= height ? TowerPlan.What.OPEN : !middle ? TowerPlan.What.BRICK : place.up() == height - 1 ? TowerPlan.What.MOUTH : TowerPlan.What.OPEN;
		});
	}

	@Test
	void aTowerIsLookedAtLayerByLayer() {
		for (int height = Tower.LOWEST; height <= Tower.HIGHEST; height++) {
			assertTrue(tower(height, Map.of()).sound());
			assertEquals(height, tower(height, Map.of()).height());
		}
		assertEquals(TowerPlan.Problem.TOO_LOW, tower(4, Map.of()).problem());
		assertEquals(TowerPlan.Problem.TOO_HIGH, tower(10, Map.of()).problem());
		TowerPlan.Place low = new TowerPlan.Place(1, 1, 0);
		TowerPlan.Place lowToo = new TowerPlan.Place(-1, 1, 2);
		TowerPlan.Place high = new TowerPlan.Place(1, 3, 0);
		TowerPlan gaps = tower(6, Map.of(high, TowerPlan.What.OPEN, low, TowerPlan.What.OTHER, lowToo, TowerPlan.What.OPEN));
		assertEquals(new TowerPlan(TowerPlan.Problem.GAP, List.of(low, lowToo), 0), gaps, "the lowest layer first, and all of it");
		TowerPlan.Place middle = new TowerPlan.Place(0, 2, 1);
		assertEquals(new TowerPlan(TowerPlan.Problem.BLOCKED, List.of(middle), 0), tower(6, Map.of(middle, TowerPlan.What.OTHER)));
		TowerPlan.Place top = new TowerPlan.Place(0, 5, 1);
		assertEquals(new TowerPlan(TowerPlan.Problem.NO_MOUTH, List.of(top), 0), tower(6, Map.of(top, TowerPlan.What.OPEN)));
		assertEquals(8, tower(0, Map.of()).places().size() + 1, "nothing but the hearth yet");
	}

	@Test
	void whatIsNotLoadedIsTakenToBeRight() {
		for (int side = 0; side < 3; side++) {
			int edge = side;
			TowerPlan half = TowerPlan.look(place -> place.deep() >= edge ? TowerPlan.What.UNSEEN : place.up() < 6 ? TowerPlan.What.BRICK : TowerPlan.What.OPEN);
			if (edge < 2) {
				assertTrue(half.sound(), "the back from row " + edge + " on is unseen: " + half);
			}
		}
		assertTrue(TowerPlan.look(place -> place.across() == 1 ? TowerPlan.What.UNSEEN : place.across() == 0 && place.deep() == 1
				? place.up() == 5 ? TowerPlan.What.MOUTH : TowerPlan.What.OPEN : TowerPlan.What.BRICK).sound());
	}

	@Test
	void airMakesSteelAndTooMuchUndoesIt() {
		assertEquals(Blow.Stage.PIG_IRON, Blow.stage(0));
		assertEquals(Blow.Stage.STEEL, Blow.stage(Blow.TO_STEEL));
		assertEquals(Blow.Stage.SOFT_IRON, Blow.stage(Blow.TO_SOFT_IRON));
		int last = 0;
		for (double blown = 0; blown < 700; blown++) {
			int signal = Blow.signal(blown);
			assertTrue(signal >= last && signal >= 1 && signal <= 15);
			assertEquals(Blow.stage(blown) == Blow.Stage.STEEL, signal == Blow.SIGNAL_OF_STEEL);
			last = signal;
		}
		assertEquals(150, Blow.mixed(200, 3, 4), 1e-9, "one fresh ingot to three");
		assertEquals(0, Blow.mixed(200, 0, 4), 1e-9);
	}

	@Test
	void oneOreNeverGivesMoreThanThreeIngots() {
		int most = 2 * (Washing.ROASTED + 1);
		assertTrue(most <= 27, "washed, roasted and lucky both times: " + most + " nuggets");
		assertTrue(9 < Washing.WASHED && Washing.WASHED < Washing.ROASTED, "each step gives a little more");
		assertTrue(Tower.NUGGETS_OF_RAW < 2 * 9, "the tower is no way around the gristjaw");
		assertTrue(Washing.finds(0) && !Washing.finds(Washing.CHANCE));
		for (Substance substance : BOOK.substances()) {
			assertEquals(substance.mined(), BOOK.knows(substance.beside()), substance.id());
		}
	}

	@Test
	void theVesselTipsAndSwingsBack() {
		double tilt = 0;
		for (int i = 0; i < 20; i++) {
			tilt = Blow.tilt(tilt, -32);
		}
		assertEquals(1, tilt, 1e-9);
		assertFalse(Blow.upright(tilt));
		for (int i = 0; i < 20; i++) {
			tilt = Blow.tilt(tilt, 0);
		}
		assertTrue(Blow.upright(tilt));
	}

	/** Iron 250, 6, 2 and 15 of armor; diamond 1561, 8, 3 and 20. */
	@Test
	void steelIsBetterThanIronAndLessThanDiamond() {
		Gear steel = gear("steel");
		assertEquals("iron", steel.level());
		assertTrue(steel.tool().durability() > 250 && steel.tool().durability() < 1561);
		assertTrue(steel.tool().speed() > 6 && steel.tool().speed() < 8);
		assertTrue(steel.tool().damage() > 2 && steel.tool().damage() < 3);
		float sum = wear(steel)[0] + wear(steel)[1] + wear(steel)[2] + wear(steel)[3];
		assertTrue(sum > 15 && sum < 20 && steel.worn().durability() > 15 && steel.worn().durability() < 33);
		for (Gear gear : Metallurgy.GEAR) {
			if (gear.level().equals("stone")) {
				assertTrue(gear.tool().durability() < steel.tool().durability(), gear.id());
			}
		}
	}

	/** Each better than the last in all that counts, and the best of them no better than netherite in anything. */
	@Test
	void theSteelsClimbBetweenIronAndNetherite() {
		double[] last = {250, 6, 2, 15, 0, 15};
		for (String id : List.of("steel", "carbon_steel", "diamond_steel", "netherite_steel")) {
			double[] now = numbers(gear(id));
			for (int i = 0; i < now.length; i++) {
				assertTrue(now[i] > last[i], id + " at number " + i + ": " + now[i] + " after " + last[i]);
			}
			last = now;
		}
		assertEquals("diamond", gear("diamond_steel").level());
		double[] diamond = {1561, 8, 3, 20, 2, 33};
		double[] netherite = {2031, 9, 4, 20, 3, 37};
		for (int i = 0; i < 6; i++) {
			assertTrue(numbers(gear("diamond_steel"))[i] < diamond[i], "diamond steel is not diamond, number " + i);
			assertTrue(last[i] <= netherite[i], "netherite steel must not pass netherite, number " + i);
		}
		Gear black = gear("netherite_steel");
		assertTrue(black.tool().enchant() <= 15 && black.worn().enchant() <= 15 && black.worn().knockback() < 0.1F);
		assertEquals(Trait.NONE, black.trait());
	}

	private static double[] numbers(Gear gear) {
		return new double[] {gear.tool().durability(), gear.tool().speed(), gear.tool().damage(), wear(gear)[0] + wear(gear)[1] + wear(gear)[2] + wear(gear)[3],
				gear.worn().toughness(), gear.worn().durability()};
	}
}
