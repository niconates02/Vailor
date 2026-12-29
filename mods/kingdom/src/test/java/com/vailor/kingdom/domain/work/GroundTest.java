package com.vailor.kingdom.domain.work;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Blueprint;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.work.Tree.Part;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Trees, quarries and blueprints: work that takes the world apart or puts it together. */
class GroundTest {
	// ---- Trees

	private static Map<Spot, Part> oak(int x) {
		var world = new HashMap<Spot, Part>();
		world.put(new Spot(x, 0, 0), Part.SOIL);
		for (int y = 1; y <= 5; y++) {
			world.put(new Spot(x, y, 0), Part.LOG);
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				world.putIfAbsent(new Spot(x + dx, 5, dz), Part.LEAVES);
				world.putIfAbsent(new Spot(x + dx, 6, dz), Part.LEAVES);
			}
		}
		return world;
	}

	private static Optional<Tree> at(Map<Spot, Part> world, int x) {
		return Tree.at(new Spot(x, 1, 0), spot -> world.getOrDefault(spot, Part.WILD));
	}

	@Test
	void aTreeIsFelledFromTheTopAndRemembersItsRoot() {
		Tree tree = at(oak(0), 0).orElseThrow();
		assertEquals(5, tree.logs().size());
		assertEquals(new Spot(0, 5, 0), tree.logs().getFirst());
		assertEquals(List.of(new Spot(0, 1, 0)), tree.roots());
	}

	@Test
	void aPostIsNotATree() {
		var world = oak(0);
		world.values().removeIf(part -> part == Part.LEAVES);
		assertTrue(at(world, 0).isEmpty());
	}

	@Test
	void aTreeThatHoldsAnythingUpIsLeftAlone() {
		var world = oak(0);
		world.put(new Spot(1, 3, 0), Part.BUILT);
		assertTrue(at(world, 0).isEmpty());
	}

	// ---- Quarries

	private static final Box STAKES = new Box(new Spot(0, 60, 0), new Spot(8, 64, 7));

	@Test
	void aQuarryNeedsRoomForAStair() {
		assertNull(Quarry.inside(new Box(new Spot(0, 60, 0), new Spot(3, 64, 9)), 63));
		assertNotNull(Quarry.inside(STAKES, 63));
	}

	/** Digs out the whole thing, and after each layer checks that every place in it can still be walked out of. */
	@Test
	void theWayOutIsNeverLost() {
		Quarry quarry = Quarry.inside(STAKES, 63);
		var dug = new HashSet<Spot>();
		int lowest = 63;
		for (List<Spot> layer = quarry.next(spot -> !dug.contains(spot)); !layer.isEmpty(); layer = quarry.next(spot -> !dug.contains(spot))) {
			int y = layer.getFirst().y();
			assertTrue(y <= lowest, "went back up to " + y);
			lowest = y;
			for (Spot spot : layer) {
				assertEquals(y, spot.y());
				assertTrue(spot.x() > 0 && spot.x() < 8 && spot.z() > 0 && spot.z() < 7, "dug under the stakes at " + spot);
				dug.add(spot);
			}
			assertTrue(canWalkOut(dug, layer.getFirst()), "no way out of layer " + y);
		}
		assertEquals(quarry.layers(), 64 - lowest);
	}

	/** A torch stands on a step that is never dug, in a place that is, and the floor is never far from one. */
	@Test
	void theLightsOfAQuarryStandOnItsStair() {
		Quarry quarry = Quarry.inside(STAKES, 63);
		List<Spot> lights = quarry.lights();
		assertFalse(lights.isEmpty());
		for (Spot light : lights) {
			assertTrue(quarry.isStair(light.below()) && !quarry.isStair(light), "not on a step: " + light);
			assertTrue(light.y() > 63 - quarry.layers(), "below the deepest layer: " + light);
		}
		for (int i = 1; i < lights.size(); i++) {
			assertEquals(6, lights.get(i - 1).y() - lights.get(i).y());
		}
		assertTrue(lights.getLast().y() - (63 - quarry.layers()) <= 7, "dark at the bottom");
	}

	private static boolean canWalkOut(HashSet<Spot> dug, Spot from) {
		var seen = new HashSet<Spot>(List.of(from));
		var queue = new ArrayDeque<Spot>(seen);
		while (!queue.isEmpty()) {
			Spot at = queue.remove();
			if (at.y() == 64) {
				return true;
			}
			for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				for (int up = -1; up <= 1; up++) {
					Spot to = at.offset(step[0], up, step[1]);
					boolean open = to.y() >= 64 || dug.contains(to), ground = !dug.contains(to.below()) && to.y() <= 64;
					if (open && ground && seen.add(to)) {
						queue.add(to);
					}
				}
			}
		}
		return false;
	}

	// ---- Blueprints

	private static final Box HUT = new Box(new Spot(-1, 60, 4), new Spot(2, 62, 6));

	@Test
	void aBlueprintKnowsWhatIsMissing() {
		Blueprint hut = Blueprint.of(HUT, spot -> spot.y() == 60 ? "stone" : spot.equals(new Spot(2, 62, 6)) ? "lamp" : "");
		assertEquals("stone", hut.at(new Spot(-1, 60, 5)));
		assertEquals("lamp", hut.at(new Spot(2, 62, 6)));
		assertEquals("", hut.at(new Spot(2, 61, 6)));
		assertEquals(List.of(new Spot(-1, 60, 4), new Spot(2, 62, 6)), hut.missing(spot -> spot.equals(new Spot(-1, 60, 4)) || spot.y() > 60));
	}

	@Test
	void whatItsOwnerChangesIsTakenOver() {
		Blueprint hut = Blueprint.of(HUT, spot -> "stone");
		Spot window = new Spot(0, 61, 4);
		Blueprint now = hut.with(List.of(window, new Spot(99, 0, 0)), spot -> "glass");
		assertEquals("glass", now.at(window));
		assertEquals("stone", now.at(new Spot(1, 61, 4)));
		assertFalse(hut.at(window).equals("glass"));
	}

	// ---- Goods

	@Test
	void theLedgerTurnsOverEachDayAndKeepsTheBalance() {
		var ledger = new Ledger();
		ledger.made("bread", 3, 100);
		ledger.used("bread", 1, 200);
		ledger.made("bread", 2, 24_100);
		assertEquals(Map.of("bread", 3), ledger.yesterday().made());
		assertEquals(Map.of("bread", 2), ledger.today().made());
		assertEquals(Map.of("bread", 4), ledger.balance());
		ledger.used("bread", 1, 96_000);
		assertTrue(ledger.yesterday().made().isEmpty(), "days ago is not yesterday");
	}

	@Test
	void practiceMakesFaster() {
		assertEquals(100, Mastery.ticks(100, 0));
		assertEquals(40, Mastery.ticks(100, 1));
		assertFalse(Mastery.sparesOne(0, 0));
		assertTrue(Mastery.sparesOne(1, 0.2));
	}
}
