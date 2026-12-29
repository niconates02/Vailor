package com.vailor.household.domain.band;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.household.domain.Spot;
import com.vailor.household.domain.elf.Day;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BandTest {
	private static final int DAYS = 1000;
	/** Chunks from the middle to the edge of what moves around a player, as the game sets it for one who plays alone. */
	private static final int REACH = 10;

	private record Came(double x, double z, long at, Haunt haunt) {
	}

	@Test
	void eachKindOfLandHasItsOwnChance() {
		var dice = new Random(26);
		for (var expected : Map.of(Haunt.SURFACE, 2000, Haunt.CAVES, 1200, Haunt.NETHER, 1000, Haunt.GEODE, 600, Haunt.END, 100, Haunt.PALE_GARDEN, 10, Haunt.DAPPLED_FOREST, 100).entrySet()) {
			int throwsMade = expected.getValue() * 10_000, bands = 0;
			for (int i = 0; i < throwsMade; i++) {
				bands += Throw.bringsABand(expected.getKey(), dice) ? 1 : 0;
			}
			System.out.printf("COMPLETE %s: %d bands from %d chunks, one in %.0f%n", expected.getKey(), bands, throwsMade, (double) throwsMade / bands);
			assertTrue(bands > 9600 && bands < 10_400, expected.getKey() + ": " + bands + " bands where about 10000 should be");
		}
	}

	@Test
	void halfOfThemAreGroupsAndTheRestPairsAndSingles() {
		var dice = new Random(26);
		var sizes = new int[Rarity.GROUP_MOST + 2];
		int many = 100_000;
		for (int i = 0; i < many; i++) {
			sizes[Party.size(dice)]++;
		}
		System.out.printf("COMPLETE sizes of %d bands: %s%n", many, Arrays.toString(sizes));
		assertEquals(0, sizes[0] + sizes[Rarity.GROUP_MOST + 1]);
		assertEquals(0.25, (double) sizes[1] / many, 0.01);
		assertEquals(0.25, (double) sizes[2] / many, 0.01);
		for (int size = Rarity.GROUP_LEAST; size < Rarity.GROUP_MOST; size++) {
			assertTrue(sizes[size] > sizes[size + 1] && sizes[size + 1] > 0, "no fewer of " + (size + 1) + " than of " + size);
		}
		assertEquals(Party.SINGLE, Party.of(1));
		assertEquals(Party.PAIR, Party.of(2));
		assertEquals(Party.GROUP, Party.of(9));
	}

	@Test
	void everybodyHasASeatByTheFire() {
		for (int many = 1; many <= Rarity.GROUP_MOST; many++) {
			for (int i = 0; i < many; i++) {
				Ring one = Ring.seat(i, many);
				assertTrue(one.far() >= 1.5 && one.far() < 3, "seat " + i + " of " + many);
				for (int j = 0; j < i; j++) {
					Ring other = Ring.seat(j, many);
					double apart = Math.hypot(Math.cos(one.way()) * one.far() - Math.cos(other.way()) * other.far(), Math.sin(one.way()) * one.far() - Math.sin(other.way()) * other.far());
					assertTrue(apart > 1.2, "seats " + i + " and " + j + " of " + many + " are " + apart + " apart");
				}
			}
		}
	}

	@Test
	void whoIsAloneIsShyerAndANightHasAnEnd() {
		assertEquals(Nerve.Feeling.WALKS_OFF, Nerve.about(Nerve.seems(25, true), false, false, false));
		assertEquals(Nerve.Feeling.CALM, Nerve.about(Nerve.seems(25, false), false, false, false));
		assertEquals(Nerve.Feeling.WATCHES, Nerve.about(Nerve.seems(6, true), true, false, false));
		for (long clock : new long[] {0, 6000, 14_000, 23_699, 5L * Day.LENGTH + 100}) {
			assertEquals(Hours.Doing.TRAVEL, Hours.at(clock + Hours.untilMorning(clock), true));
			assertTrue(Hours.untilMorning(clock) < Day.LENGTH);
		}
	}

	@Test
	void aChunkIsNotThrownAgainForSixtyDays() {
		assertTrue(Throw.isDue(null, 0));
		assertFalse(Throw.isDue(500L, 500) || Throw.isDue(500L, 500 + 60L * Day.LENGTH - 1));
		assertTrue(Throw.isDue(500L, 500 + 60L * Day.LENGTH));
	}

	@Test
	void theDragonsIslandIsNoPlaceForThem() {
		assertTrue(Rarity.isTheDragons(new Spot(0, 64, 0)) && Rarity.isTheDragons(new Spot(-300, 64, 200)));
		assertFalse(Rarity.isTheDragons(new Spot(1100, 64, 0)));
	}

	/** A thousand days of somebody who goes about in the overworld, if every chunk had a fitting place. Many have none, so in the game there are fewer. */
	private static int play(String who, double blocksADay, double territory, long seed) {
		var dice = new Random(seed);
		var thrown = new HashMap<Long, Long>();
		var came = new ArrayList<Came>();
		double x = 0, z = 0, toX = 0, toZ = 0;
		long chunks = 0;
		int steps = (int) Math.max(1, blocksADay / 16);
		for (int day = 0; day < DAYS; day++) {
			for (int step = 0; step < steps; step++) {
				if (Math.hypot(toX - x, toZ - z) < 20) {
					toX = (dice.nextDouble() - 0.5) * territory;
					toZ = (dice.nextDouble() - 0.5) * territory;
				}
				double way = Math.atan2(toZ - z, toX - x), far = blocksADay / steps;
				x += Math.cos(way) * far;
				z += Math.sin(way) * far;
				long now = (long) day * Day.LENGTH + (long) step * Day.LENGTH / steps;
				int cx = (int) Math.floor(x / 16), cz = (int) Math.floor(z / 16);
				for (int dx = -REACH; dx <= REACH; dx++) {
					for (int dz = -REACH; dz <= REACH; dz++) {
						long key = (long) (cx + dx) << 32 | (cz + dz) & 0xFFFFFFFFL;
						if (!Throw.isDue(thrown.get(key), now)) {
							continue;
						}
						thrown.put(key, now);
						chunks++;
						for (Haunt haunt : new Haunt[] {Haunt.SURFACE, Haunt.CAVES}) {
							if (Throw.bringsABand(haunt, dice)) {
								came.add(new Came((cx + dx) * 16, (cz + dz) * 16, now, haunt));
							}
						}
					}
				}
			}
		}
		double nearest = Double.MAX_VALUE;
		for (int i = 0; i < came.size(); i++) {
			for (int j = 0; j < i; j++) {
				if (came.get(i).at - came.get(j).at <= Rarity.LONGEST_STAY) {
					nearest = Math.min(nearest, Math.hypot(came.get(i).x - came.get(j).x, came.get(i).z - came.get(j).z));
				}
			}
		}
		long above = came.stream().filter(one -> one.haunt == Haunt.SURFACE).count();
		System.out.printf("COMPLETE %s: %d chunks thrown in %d days, %d bands on the surface and %d in caves, one in %.1f days; nearest within %d days %s%n", who, chunks, DAYS, above, came.size() - above,
				(double) DAYS / Math.max(1, came.size()), Rarity.LONGEST_STAY / Day.LENGTH, nearest == Double.MAX_VALUE ? "never two" : Math.round(nearest) + " blocks");
		double expected = chunks / 2000.0 + chunks / 1200.0;
		assertTrue(Math.abs(came.size() - expected) < 4.5 * Math.sqrt(expected) + 1, came.size() + " bands where about " + expected + " should be");
		return came.size();
	}

	@Test
	void aThousandDaysInTheOverworld() {
		int home = play("Who stays at home", 200, 300, 6), about = play("Who moves about", 600, 6000, 1), far = play("Who travels far", 2500, 40_000, 7);
		assertTrue(home < about && about < far, "going about does not help: " + home + ", " + about + ", " + far);
	}

	@Test
	void theyTravelByDayAndOnePlaysWhileTheOthersSleep() {
		assertEquals(Hours.Doing.TRAVEL, Hours.at(6000, false));
		assertEquals(Hours.Doing.SIT, Hours.at(13_000, false));
		assertEquals(Hours.Doing.SLEEP, Hours.at(16_000, false));
		assertEquals(Hours.Doing.SIT, Hours.at(16_000, true));
		assertEquals(Hours.Doing.SLEEP, Hours.at(3 * Day.LENGTH + 20_000L, true));
		assertEquals(Hours.Doing.TRAVEL, Hours.at(23_800, true));
	}

	@Test
	void onlyWhoCreepsOrBringsFoodComesNear() {
		assertEquals(Nerve.Feeling.STEPS_AWAY, Nerve.about(6, false, false, false));
		assertEquals(Nerve.Feeling.WALKS_OFF, Nerve.about(12, false, false, false));
		assertEquals(Nerve.Feeling.STEPS_AWAY, Nerve.about(12, false, true, false));
		assertEquals(Nerve.Feeling.CALM, Nerve.about(25, false, true, false));
		assertEquals(Nerve.Feeling.WATCHES, Nerve.about(2, true, false, false));
		assertEquals(Nerve.Feeling.WATCHES, Nerve.about(2, false, false, true));
		assertEquals(Nerve.Feeling.STEPS_AWAY, Nerve.about(6, false, true, true));
		assertTrue(Nerve.isWokenBy(4, false, false) && Nerve.isWokenBy(10, false, true));
		assertFalse(Nerve.isWokenBy(1, true, false) || Nerve.isWokenBy(6, false, false));
	}

	@Test
	void aJourneyStaysInItsLandAndEnds() {
		var journey = new Journey(new UUID(1, 2), Haunt.SURFACE, Party.GROUP, new Spot(100, 64, 100), 0, 5000, Journey.UNMET);
		assertTrue(journey.leadsTo(200, 100) && !journey.leadsTo(300, 100));
		assertEquals(Math.PI, Math.abs(journey.back(200, 100)), 1e-9);
		assertFalse(journey.isMet() || journey.isOver(1L << 40), "their days count before anybody has come near");
		Journey met = journey.met(700);
		assertTrue(met.isMet() && met.isOver(5700) && !met.isOver(5699) && met.met(3000).equals(met));
		assertTrue(new Journey(new UUID(1, 2), Haunt.GEODE, Party.GROUP, new Spot(100, 64, 100), 0, 0, 0).leadsTo(104, 100) && !new Journey(new UUID(1, 2), Haunt.GEODE, Party.GROUP, new Spot(100, 64, 100), 0, 0, 0).leadsTo(110, 100));
	}

	@Test
	void everyNoteCanBePlayed() {
		for (int which = -3; which < 3; which++) {
			int sounds = 0;
			for (int beat = 0; beat < Tune.beats(which); beat++) {
				float pitch = Tune.pitch(which, beat);
				assertTrue(pitch == 0 || pitch >= 0.5F && pitch <= 2, "pitch " + pitch);
				sounds += pitch > 0 ? 1 : 0;
			}
			assertTrue(sounds >= 10);
		}
	}
}
