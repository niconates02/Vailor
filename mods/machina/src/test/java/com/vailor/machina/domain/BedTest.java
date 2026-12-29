package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.belt.Bed;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BedTest {
	private static final double CLOSE = 1e-9;

	/** A dead end. */
	private static final Bed.Exit<Integer> WALL = new Bed.Exit<>() {
		@Override
		public double clear() {
			return Bed.SPACING;
		}

		@Override
		public Optional<Integer> take(Integer load, double past) {
			return Optional.of(load);
		}
	};

	/** The next bed of a line that runs forwards or backwards. */
	private static Bed.Exit<Integer> onto(Bed<Integer> next, boolean forwards) {
		return new Bed.Exit<>() {
			@Override
			public double clear() {
				return next.clearFrom(!forwards);
			}

			@Override
			public Optional<Integer> take(Integer load, double past) {
				return next.add(load, forwards ? past : 1 - past) ? Optional.empty() : Optional.of(load);
			}
		};
	}

	@Test
	void aLoadCrossesOneBlockInTheTimeItsSpeedSays() {
		Bed<Integer> bed = new Bed<>();
		Bed<Integer> next = new Bed<>();
		bed.add(1, 0);
		double step = Bed.stepAt(30);
		assertEquals(0.05, step, CLOSE);
		for (int i = 0; i < 19; i++) {
			assertFalse(bed.advance(step, onto(next, true)), "nothing to tell while it only rides");
		}
		assertEquals(0.95, bed.riders().getFirst().place(), CLOSE);
		bed.advance(step, onto(next, true));
		bed.advance(step, onto(next, true));
		assertTrue(bed.isEmpty());
		assertEquals(1, next.riders().size());
	}

	@Test
	void loadsQueueAtADeadEndWithoutPassingItOrEachOther() {
		Bed<Integer> bed = new Bed<>();
		for (int load = 0; load < 4; load++) {
			assertTrue(bed.add(load, 0));
			for (int i = 0; i < 40; i++) {
				bed.advance(0.03, WALL);
			}
		}
		assertTrue(bed.held());
		assertEquals(List.of(3, 2, 1, 0), bed.riders().stream().map(Bed.Rider::load).toList());
		for (int i = 0; i < 4; i++) {
			assertEquals(0.25 + 0.25 * i, bed.riders().get(i).place(), CLOSE);
		}
		assertTrue(bed.add(9, 0), "one more fits right at the edge");
		assertFalse(bed.add(10, 0.1), "a full bed takes nothing");
	}

	@Test
	void runningBackwardsIsTheMirrorOfRunningForwards() {
		Bed<Integer> there = new Bed<>();
		Bed<Integer> back = new Bed<>();
		there.add(1, 0.2);
		there.add(2, 0.6);
		back.add(1, 0.8);
		back.add(2, 0.4);
		for (int i = 0; i < 30; i++) {
			assertEquals(there.advance(0.04, WALL), back.advance(-0.04, WALL));
			assertEquals(there.riders().getFirst().place(), 1 - back.riders().getLast().place(), CLOSE);
			assertEquals(there.riders().getLast().place(), 1 - back.riders().getFirst().place(), CLOSE);
		}
	}

	@Test
	void aBedTurnedRoundLeavesItsLoadsWhereTheyLie() {
		Bed<Integer> bed = new Bed<>();
		bed.add(1, 0.1);
		bed.add(2, 0.7);
		bed.turnRound();
		assertEquals(List.of(2, 1), bed.riders().stream().map(Bed.Rider::load).toList());
		assertEquals(0.3, bed.riders().getFirst().place(), CLOSE);
	}

	@Test
	void whatAnExitTakesInPartStaysInPart() {
		Bed<Integer> bed = new Bed<>();
		bed.add(64, 0.99);
		assertTrue(bed.advance(0.05, new Bed.Exit<>() {
			@Override
			public double clear() {
				return Bed.SPACING;
			}

			@Override
			public Optional<Integer> take(Integer load, double past) {
				return Optional.of(load - 10);
			}
		}));
		assertEquals(54, bed.riders().getFirst().load());
	}

	/** A watcher who hears only what {@link Bed#advance} reports never sees a load far from where it is. */
	@Test
	void aWatcherStaysClose() {
		Bed<Integer> real = new Bed<>();
		Bed<Integer> seen = new Bed<>();
		Random random = new Random(5);
		boolean[] open = {true};
		int news = 0;
		for (int tick = 0; tick < 4000; tick++) {
			if (random.nextInt(60) == 0) {
				open[0] = !open[0];
			}
			boolean changed = random.nextInt(9) == 0 && real.add(tick, 0);
			changed |= real.advance(0.05, new Bed.Exit<>() {
				@Override
				public double clear() {
					return Bed.SPACING;
				}

				@Override
				public Optional<Integer> take(Integer load, double past) {
					return open[0] ? Optional.empty() : Optional.of(load);
				}
			});
			seen.watch(0.05);
			if (changed) {
				news++;
				seen.clear();
				real.riders().forEach(r -> seen.restore(r.load(), r.place()));
				seen.restoreHeld(real.held());
			}
			for (int i = 0; i < real.riders().size(); i++) {
				assertEquals(real.riders().get(i).place(), seen.riders().get(i).place(), 0.051, "tick " + tick);
			}
		}
		assertTrue(news < 1600, "told " + news + " times in 4000 ticks");
	}

	/** A line of beds that stops, reverses, blocks and loses beds never loses, doubles or crowds a load. */
	@Test
	void loadsAreNeverLostOrDoubled() {
		Random random = new Random(11);
		for (int round = 0; round < 40; round++) {
			List<Bed<Integer>> line = new ArrayList<>();
			for (int i = 0; i < 5; i++) {
				line.add(new Bed<>());
			}
			List<Integer> out = new ArrayList<>();
			int put = 0;
			double speed = 0.05;
			for (int tick = 0; tick < 1500; tick++) {
				if (random.nextInt(100) == 0) {
					speed = (random.nextInt(9) - 4) * 0.1;
				}
				double step = speed;
				if (random.nextInt(4) == 0 && line.get(random.nextInt(5)).add(put, random.nextDouble())) {
					put++;
				}
				if (random.nextInt(300) == 0) {
					int broken = random.nextInt(5);
					out.addAll(line.get(broken).clear());
					line.set(broken, new Bed<>());
				}
				boolean open = random.nextInt(3) == 0;
				Bed.Exit<Integer> end = new Bed.Exit<>() {
					@Override
					public double clear() {
						return Bed.SPACING;
					}

					@Override
					public Optional<Integer> take(Integer load, double past) {
						if (!open) {
							return Optional.of(load);
						}
						out.add(load);
						return Optional.empty();
					}
				};
				for (int i = 0; i < 5; i++) {
					int next = step > 0 ? i + 1 : i - 1;
					line.get(i).advance(step, next < 0 || next > 4 ? end : onto(line.get(next), step > 0));
				}
				for (Bed<Integer> bed : line) {
					for (int i = 0; i < bed.riders().size(); i++) {
						double place = bed.riders().get(i).place();
						assertTrue(place >= -CLOSE && place <= 1 + CLOSE, "place " + place);
						assertTrue(i == 0 || place - bed.riders().get(i - 1).place() >= Bed.SPACING - 1e-5, "loads too close");
					}
				}
			}
			line.forEach(bed -> out.addAll(bed.clear()));
			List<Integer> all = new ArrayList<>();
			for (int i = 0; i < put; i++) {
				all.add(i);
			}
			assertEquals(all, out.stream().sorted().toList());
		}
	}
}
