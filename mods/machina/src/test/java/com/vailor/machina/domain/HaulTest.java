package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.lift.Haul;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class HaulTest {
	private static Set<Spot> wall(int wide, int high) {
		Set<Spot> spots = new HashSet<>();
		for (int x = 0; x < wide; x++) {
			for (int y = 0; y < high; y++) {
				spots.add(new Spot(x, y, 0));
			}
		}
		return spots;
	}

	@Test
	void aRopeHoldsWhatIsJoinedAndNothingElse() {
		Set<Spot> all = wall(4, 5);
		all.add(new Spot(5, 0, 0));
		all.add(new Spot(4, 5, 0));
		assertEquals(wall(4, 5), Haul.grab(new Spot(2, 4, 0), all::contains).orElseThrow());
	}

	@Test
	void aRopeHoldsSixtyFourBlocksAndNoMore() {
		assertEquals(64, Haul.grab(new Spot(0, 0, 0), wall(8, 8)::contains).orElseThrow().size());
		assertTrue(Haul.grab(new Spot(0, 0, 0), wall(13, 5)::contains).isEmpty());
	}

	@Test
	void oneBlockInTheWayStopsAllOfIt() {
		Set<Spot> gate = wall(3, 3);
		assertTrue(Haul.step(gate, true, spot -> !spot.equals(new Spot(2, 3, 0))).isEmpty());
		Haul.Step step = Haul.step(gate, true, spot -> !gate.contains(spot)).orElseThrow();
		assertEquals(Set.of(new Spot(0, 3, 0), new Spot(1, 3, 0), new Spot(2, 3, 0)), step.entering());
		assertEquals(Set.of(new Spot(0, 0, 0), new Spot(1, 0, 0), new Spot(2, 0, 0)), step.left());
	}

	/** Up and down among random blocks: never more or fewer blocks, never into another. */
	@Test
	void aLoadKeepsItsShape() {
		Random random = new Random(3);
		for (int round = 0; round < 200; round++) {
			Set<Spot> stones = new HashSet<>();
			Set<Spot> cells = new HashSet<>();
			for (int i = 0; i < 40; i++) {
				cells.add(new Spot(random.nextInt(4), random.nextInt(4), random.nextInt(4)));
				stones.add(new Spot(random.nextInt(4), random.nextInt(12) - 4, random.nextInt(4)));
			}
			Set<Spot> load = Haul.grab(cells.iterator().next(), cells::contains).orElseThrow();
			stones.removeAll(load);
			int size = load.size();
			for (int i = 0; i < 20; i++) {
				Set<Spot> before = load;
				load = Haul.step(load, random.nextBoolean(), spot -> !stones.contains(spot)).map(Haul.Step::into).orElse(load);
				assertEquals(size, load.size());
				assertTrue(load.stream().noneMatch(stones::contains));
				int rise = new TreeSet<>(load).getFirst().y() - new TreeSet<>(before).getFirst().y();
				assertTrue(Math.abs(rise) <= 1);
			}
		}
	}

	@Test
	void theDrumSetsThePace() {
		assertEquals(25, Haul.ticksPerBlock(32));
		assertEquals(25, Haul.ticksPerBlock(-32));
		assertEquals(5, Haul.ticksPerBlock(256));
		assertEquals(4, Haul.weight(16));
	}
}
