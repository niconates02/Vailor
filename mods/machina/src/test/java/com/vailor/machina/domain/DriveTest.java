package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.drive.Axis;
import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.domain.drive.Drivetrain;
import com.vailor.machina.domain.drive.Motion;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.drive.Part.Teeth;
import com.vailor.machina.domain.drive.Side;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.drive.Train;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DriveTest {
	private static final Part ALONG_X = Part.shaft(Axis.X);
	private final Drivetrain drivetrain = new Drivetrain();

	private void put(int x, int y, int z, Part part) {
		drivetrain.put(new Spot(x, y, z), part);
	}

	private double speed(int x, int y, int z) {
		Spot spot = new Spot(x, y, z);
		return drivetrain.train(spot).speedAt(spot);
	}

	private DriveState state(int x, int y, int z) {
		return drivetrain.train(new Spot(x, y, z)).state();
	}

	private static Part small(Axis axis) {
		return Part.gear(axis, Teeth.SMALL);
	}

	private static Part large(Axis axis) {
		return Part.gear(axis, Teeth.LARGE);
	}

	@Test
	void aShaftCarriesSpeedAndDirectionToItsEnd() {
		put(0, 0, 0, Part.end(Side.EAST).driven(new Drive(-16, 4)));
		for (int x = 1; x < 50; x++) {
			put(x, 0, 0, ALONG_X);
		}
		put(50, 0, 0, Part.end(Side.WEST).loaded(4));
		drivetrain.settle(0);
		assertEquals(-16, speed(50, 0, 0));
		assertEquals(DriveState.TURNING, state(50, 0, 0));
	}

	@Test
	void shaftsJoinOnlyEndToEnd() {
		put(0, 0, 0, ALONG_X.driven(new Drive(16, 4)));
		put(0, 1, 0, ALONG_X);
		put(1, 0, 0, Part.shaft(Axis.Z));
		drivetrain.settle(0);
		assertEquals(0, speed(0, 1, 0));
		assertEquals(0, speed(1, 0, 0));
	}

	@Test
	void smallGearsReverseAndLargeOnesHalveOrDouble() {
		put(0, 0, 0, small(Axis.X).driven(new Drive(16, 4)));
		put(0, 1, 0, small(Axis.X));
		put(0, 2, 1, large(Axis.X));
		put(1, 2, 1, large(Axis.X));
		put(1, 3, 2, small(Axis.X));
		drivetrain.settle(0);
		assertEquals(-16, speed(0, 1, 0));
		assertEquals(8, speed(0, 2, 1));
		assertEquals(8, speed(1, 2, 1));
		assertEquals(-16, speed(1, 3, 2));
	}

	@Test
	void largeGearsDoNotMeshSquareOnNorAcrossDifferentAxes() {
		put(0, 0, 0, small(Axis.Y).driven(new Drive(16, 4)));
		put(1, 0, 0, large(Axis.Y));
		put(0, 0, 1, small(Axis.X));
		drivetrain.settle(0);
		assertEquals(0, speed(1, 0, 0));
		assertEquals(0, speed(0, 0, 1));
	}

	/** Each opening of a corner is seen to turn opposite to the other, from outside. */
	@Test
	void everyCornerTurnsItsTwoShaftsLikeBevelledWheels() {
		for (Side one : Side.values()) {
			for (Side other : Side.values()) {
				if (one.axis() == other.axis()) {
					continue;
				}
				Drivetrain bent = new Drivetrain();
				Spot middle = new Spot(0, 0, 0);
				Spot in = middle.towards(one);
				Spot out = middle.towards(other);
				bent.put(in, Part.shaft(one.axis()).driven(new Drive(16, 4)));
				bent.put(middle, Part.corner(one, other));
				bent.put(out, Part.shaft(other.axis()));
				bent.settle(0);
				double inFromOutside = bent.train(in).speedAt(in) * one.sign();
				double outFromOutside = bent.train(out).speedAt(out) * other.sign();
				assertEquals(-inFromOutside, outFromOutside, one + " to " + other);
			}
		}
	}

	@Test
	void doublingTheSpeedHalvesTheStrength() {
		put(0, 0, 0, large(Axis.X).driven(new Drive(16, 8)));
		put(0, 1, 1, small(Axis.X).loaded(4));
		drivetrain.settle(0);
		assertEquals(-32, speed(0, 1, 1));
		assertEquals(4, drivetrain.train(new Spot(0, 1, 1)).strengthAt(new Spot(0, 1, 1)));
		put(0, 1, 1, small(Axis.X).loaded(4.5));
		drivetrain.settle(1);
		assertEquals(DriveState.STALLED, state(0, 0, 0));
		assertEquals(0, speed(0, 0, 0));
	}

	@Test
	void aStalledTrainRunsAgainWhenALoadIsTakenOff() {
		put(0, 0, 0, ALONG_X.driven(new Drive(16, 8)));
		put(1, 0, 0, ALONG_X.loaded(5));
		put(2, 0, 0, ALONG_X.loaded(5));
		drivetrain.settle(0);
		assertEquals(DriveState.STALLED, state(1, 0, 0));
		drivetrain.remove(new Spot(2, 0, 0));
		drivetrain.settle(1);
		assertEquals(16, speed(1, 0, 0));
	}

	@Test
	void sourcesAddTheirStrengthAtTheSlowestPace() {
		put(0, 0, 0, ALONG_X.driven(new Drive(32, 8)));
		put(1, 0, 0, ALONG_X.driven(new Drive(12, 6)));
		put(2, 0, 0, ALONG_X.loaded(14));
		drivetrain.settle(0);
		assertEquals(DriveState.TURNING, state(2, 0, 0));
		assertEquals(12, speed(2, 0, 0));
	}

	/** However sources and gears are combined, the work got out is never more than the work put in. */
	@Test
	void gearsAndSourcesNeverMakePowerFromNothing() {
		put(0, 0, 0, large(Axis.X).driven(new Drive(10, 32)));
		put(0, 1, 1, small(Axis.X).driven(new Drive(-256, 1)));
		put(1, 1, 1, ALONG_X.loaded(17));
		drivetrain.settle(0);
		assertEquals(DriveState.TURNING, state(1, 1, 1));
		assertTrue(Math.abs(speed(1, 1, 1)) * 17 <= 10 * 32 + 256);
		assertEquals(-20, speed(1, 1, 1));
	}

	@Test
	void sourcesThatFightJamAndShowWhere() {
		put(0, 0, 0, ALONG_X.driven(new Drive(16, 8)));
		put(1, 0, 0, ALONG_X);
		put(2, 0, 0, ALONG_X.driven(new Drive(-16, 1)));
		drivetrain.settle(0);
		assertEquals(DriveState.FIGHTING, state(1, 0, 0));
		assertEquals(0, speed(0, 0, 0));
		assertEquals(Set.of(new Spot(0, 0, 0), new Spot(2, 0, 0)), drivetrain.train(new Spot(1, 0, 0)).faults());
	}

	@Test
	void aRingThatAgreesTurnsAndARingThatDoesNotLocks() {
		put(0, 0, 0, small(Axis.Y).driven(new Drive(16, 8)));
		put(1, 0, 0, small(Axis.Y));
		put(1, 0, 1, small(Axis.Y));
		put(0, 0, 1, small(Axis.Y));
		drivetrain.settle(0);
		assertEquals(-16, speed(0, 0, 1));
		// A large wheel under one corner of the ring reaches another corner at a different speed.
		put(0, -1, 0, large(Axis.Y));
		put(1, -1, 1, small(Axis.Y));
		drivetrain.settle(1);
		assertEquals(DriveState.LOCKED, state(0, 0, 0));
		assertFalse(drivetrain.train(new Spot(0, 0, 0)).faults().isEmpty());
		drivetrain.remove(new Spot(1, -1, 1));
		drivetrain.settle(2);
		assertEquals(DriveState.TURNING, state(0, 0, 0));
	}

	@Test
	void gearingUpTooFarJamsWhereItIsTooFast() {
		Spot last = null;
		put(0, 0, 0, large(Axis.X).driven(new Drive(32, 1000)));
		for (int i = 1; i <= 4; i++) {
			last = new Spot(i - 1, i, i);
			drivetrain.put(last, small(Axis.X));
			put(i, i, i, large(Axis.X));
		}
		drivetrain.settle(0);
		assertEquals(DriveState.TOO_FAST, state(0, 0, 0));
		assertTrue(drivetrain.train(last).faults().contains(last));
		assertFalse(drivetrain.train(last).faults().contains(new Spot(0, 0, 0)));
	}

	@Test
	void takingAPartOutSplitsAndPuttingItBackJoins() {
		for (int x = 0; x < 5; x++) {
			put(x, 0, 0, x == 0 ? ALONG_X.driven(new Drive(16, 8)) : ALONG_X);
		}
		drivetrain.settle(0);
		drivetrain.remove(new Spot(2, 0, 0));
		drivetrain.settle(1);
		assertEquals(16, speed(1, 0, 0));
		assertEquals(DriveState.STILL, state(3, 0, 0));
		put(2, 0, 0, Part.loose(Axis.X));
		drivetrain.settle(2);
		assertEquals(DriveState.STILL, state(4, 0, 0));
		put(2, 0, 0, ALONG_X);
		drivetrain.settle(3);
		assertEquals(16, speed(4, 0, 0));
		assertSame(drivetrain.train(new Spot(0, 0, 0)), drivetrain.train(new Spot(4, 0, 0)));
	}

	@Test
	void nothingIsWorkedOutUnlessSomethingChanged() {
		put(0, 0, 0, ALONG_X.driven(new Drive(16, 8)));
		put(9, 0, 0, ALONG_X);
		assertEquals(2, drivetrain.settle(0).size());
		put(0, 0, 0, ALONG_X.driven(new Drive(16, 8)));
		assertTrue(drivetrain.settle(1).isEmpty());
		put(9, 0, 0, ALONG_X.loaded(1));
		assertEquals(1, drivetrain.settle(2).size());
	}

	/** Adding to the far end of a running line must not make the rest of it jump or be sent again. */
	@Test
	void partsThatKeepTurningTheSameWayKeepTheirAngle() {
		for (int x = 0; x < 5; x++) {
			put(x, 0, 0, x == 4 ? ALONG_X.driven(new Drive(16, 8)) : ALONG_X);
		}
		drivetrain.settle(0);
		Spot kept = new Spot(3, 0, 0);
		Motion before = drivetrain.train(kept).motionAt(kept);
		assertEquals(16 * 360 / 1200.0 * 77, before.angleAt(77), 1e-9);
		put(-1, 0, 0, ALONG_X);
		drivetrain.settle(77);
		assertTrue(before.looksLike(drivetrain.train(kept).motionAt(kept)));
		put(-2, 0, 0, ALONG_X.loaded(9));
		drivetrain.settle(100);
		Motion stalled = drivetrain.train(kept).motionAt(kept);
		assertFalse(before.looksLike(stalled));
		assertEquals(before.angleAt(100), stalled.angleAt(5000), 1e-6);
	}

	/** At every meeting point one wheel has a tooth exactly where the other has a gap, at any moment. */
	@Test
	void teethMeshEverywhereAndAlways() {
		for (int shift = 0; shift < 2; shift++) {
			Drivetrain gears = new Drivetrain();
			Map<Spot, Teeth> wheels = new HashMap<>();
			wheels.put(new Spot(shift, 0, 0), Teeth.SMALL);
			wheels.put(new Spot(shift + 1, 0, 0), Teeth.SMALL);
			wheels.put(new Spot(shift + 1, 0, 1), Teeth.SMALL);
			wheels.put(new Spot(shift + 2, 0, 2), Teeth.LARGE);
			wheels.put(new Spot(shift + 3, 0, 3), Teeth.SMALL);
			wheels.put(new Spot(shift + 3, 0, 4), Teeth.SMALL);
			wheels.forEach((spot, teeth) -> gears.put(spot, Part.gear(Axis.Y, teeth)));
			Spot first = new Spot(shift, 0, 0);
			gears.put(first, Part.gear(Axis.Y, Teeth.SMALL).driven(new Drive(13, 1)));
			gears.settle(0);
			int met = 0;
			for (Spot a : wheels.keySet()) {
				for (Spot b : wheels.keySet()) {
					Train train = gears.train(a);
					double pace = Math.abs(train.speedAt(a) * wheels.get(a).count());
					int apart = Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z());
					boolean largeOne = wheels.get(a) != wheels.get(b);
					if (apart != (largeOne ? 2 : 1) || (largeOne && (a.x() == b.x() || a.z() == b.z()))) {
						continue;
					}
					assertEquals(pace, Math.abs(train.speedAt(b) * wheels.get(b).count()));
					for (int time = 0; time < 200; time += 7) {
						double sum = toothPhase(train, wheels, a, b, time) + toothPhase(train, wheels, b, a, time);
						assertEquals(0.5, sum - Math.floor(sum), 1e-6, a + " and " + b + " at " + time);
					}
					met++;
				}
			}
			assertEquals(10, met);
		}
	}

	/** How far wheel {@code a} is past having a tooth pointing at {@code b}, in teeth. Turning is about +Y. */
	private static double toothPhase(Train train, Map<Spot, Teeth> wheels, Spot a, Spot b, int time) {
		double towards = Math.toDegrees(Math.atan2(-(b.z() - a.z()), b.x() - a.x()));
		double angle = train.motionAt(a).angleAt(time) + Part.toothOffset(wheels.get(a), a);
		return (towards - angle) * wheels.get(a).count() / 360;
	}

	@Test
	void wheelsThatWouldGrowIntoEachOtherAreNoticed() {
		Spot middle = new Spot(0, 0, 0);
		assertTrue(Part.overlap(large(Axis.Y), middle, small(Axis.Y), new Spot(1, 0, 0)));
		assertTrue(Part.overlap(large(Axis.Y), middle, large(Axis.Y), new Spot(1, 0, 1)));
		assertFalse(Part.overlap(large(Axis.Y), middle, small(Axis.Y), new Spot(1, 0, 1)));
		assertFalse(Part.overlap(small(Axis.Y), middle, small(Axis.Y), new Spot(1, 0, 0)));
		assertFalse(Part.overlap(large(Axis.Y), middle, large(Axis.Y), new Spot(0, 1, 0)));
		assertFalse(Part.overlap(large(Axis.Y), middle, ALONG_X, new Spot(1, 0, 0)));
	}

	/** Builds and breaks trains at random. The result must always be what building it fresh would give. */
	@Test
	void anyOrderOfBuildingAndBreakingGivesTheSameTrains() {
		Random random = new Random(20);
		int[] seen = new int[DriveState.values().length];
		for (int round = 0; round < 60; round++) {
			Drivetrain grown = new Drivetrain();
			Map<Spot, Part> world = new HashMap<>();
			for (int step = 0; step < 120; step++) {
				for (int change = random.nextInt(4); change >= 0; change--) {
					Spot spot = new Spot(random.nextInt(4), random.nextInt(4), random.nextInt(4));
					if (random.nextInt(3) == 0) {
						grown.remove(spot);
						world.remove(spot);
					} else {
						Part part = randomPart(random, round % 2 == 0);
						grown.put(spot, part);
						world.put(spot, part);
					}
				}
				grown.settle(step);
				Drivetrain fresh = new Drivetrain();
				world.forEach(fresh::put);
				fresh.settle(step);
				for (int i = 0; i < 64; i++) {
					Spot spot = new Spot(i & 3, i >> 2 & 3, i >> 4);
					Train expected = fresh.train(spot);
					Train actual = grown.train(spot);
					if (expected == null) {
						assertEquals(null, actual);
						continue;
					}
					assertNotNull(actual);
					assertEquals(expected.members(), actual.members());
					assertEquals(expected.state(), actual.state());
					assertEquals(expected.faults(), actual.faults());
					assertEquals(expected.speedAt(spot), actual.speedAt(spot));
					assertEquals(expected.strengthAt(spot), actual.strengthAt(spot));
					assertEquals(expected.loadAt(spot), actual.loadAt(spot));
					seen[actual.state().ordinal()]++;
				}
			}
		}
		for (DriveState state : DriveState.values()) {
			assertTrue(seen[state.ordinal()] > 0, "the test never met " + state);
		}
	}

	/** @param flat all wheels on one axis, so that they often form rings */
	private static Part randomPart(Random random, boolean flat) {
		Axis axis = flat ? Axis.Y : Axis.values()[random.nextInt(3)];
		Side side = Side.values()[random.nextInt(6)];
		Part part = switch (random.nextInt(10)) {
			case 8, 9 -> Part.belt(Side.of(random.nextBoolean() ? Axis.X : Axis.Z, random.nextBoolean() ? 1 : -1), random.nextBoolean());
			case 0, 1 -> Part.shaft(axis);
			case 2, 3 -> small(axis);
			case 4 -> large(axis);
			case 5 -> Part.end(side);
			case 6 -> Part.loose(axis);
			default -> Part.corner(side, Side.of(side.axis() == axis ? Axis.values()[(axis.ordinal() + 1) % 3] : axis, 1));
		};
		if (random.nextInt(6) == 0) {
			part = part.driven(new Drive((random.nextBoolean() ? 1 : -1) * (8 << random.nextInt(6)), 1 + random.nextInt(16)));
		}
		return random.nextInt(4) == 0 ? part.loaded(1 + random.nextInt(8)) : part;
	}

	@Test
	void aLongLineIsQuickToChange() {
		for (int x = 0; x < 20_000; x++) {
			put(x, 0, 0, ALONG_X);
		}
		drivetrain.settle(0);
		long start = System.nanoTime();
		for (int i = 1; i <= 10; i++) {
			put(0, 0, 0, ALONG_X.driven(new Drive(i, 1)));
			drivetrain.settle(i);
		}
		assertEquals(10, speed(19_999, 0, 0));
		assertTrue(System.nanoTime() - start < 5_000_000_000L, "ten changes to 20000 parts took too long");
	}

	@Test
	void beltsInALineTurnTogetherUphillAndDown() {
		Drivetrain drivetrain = new Drivetrain();
		drivetrain.put(new Spot(0, 0, 0), Part.belt(Side.EAST, false).driven(new Drive(16, 4)));
		drivetrain.put(new Spot(1, 0, 0), Part.belt(Side.EAST, true));
		drivetrain.put(new Spot(2, 1, 0), Part.belt(Side.WEST, false));
		drivetrain.put(new Spot(3, 0, 0), Part.belt(Side.WEST, true));
		drivetrain.put(new Spot(4, 0, 0), Part.belt(Side.EAST, false));
		drivetrain.settle(0);
		for (Spot spot : new Spot[] {new Spot(1, 0, 0), new Spot(2, 1, 0), new Spot(3, 0, 0), new Spot(4, 0, 0)}) {
			assertEquals(16, drivetrain.train(spot).speedAt(spot), "belt at " + spot);
		}
	}

	@Test
	void beltsThatOnlyTouchDoNotTurnEachOther() {
		Drivetrain drivetrain = new Drivetrain();
		drivetrain.put(new Spot(0, 0, 0), Part.belt(Side.EAST, false).driven(new Drive(16, 4)));
		drivetrain.put(new Spot(1, 0, 0), Part.belt(Side.SOUTH, false));
		drivetrain.put(new Spot(-1, 1, 0), Part.belt(Side.EAST, false));
		drivetrain.put(new Spot(-1, 0, 0), Part.belt(Side.WEST, true));
		drivetrain.settle(0);
		assertEquals(0, drivetrain.train(new Spot(1, 0, 0)).speedAt(new Spot(1, 0, 0)), "a belt across the end");
		assertEquals(16, drivetrain.train(new Spot(-1, 0, 0)).speedAt(new Spot(-1, 0, 0)), "a slope joined at its foot");
		assertEquals(0, drivetrain.train(new Spot(-1, 1, 0)).speedAt(new Spot(-1, 1, 0)), "a belt one block up");
	}

	@Test
	void beltsSideBySideShareTheirShaft() {
		Drivetrain drivetrain = new Drivetrain();
		drivetrain.put(new Spot(0, 0, 0), Part.belt(Side.EAST, false).driven(new Drive(16, 4)));
		drivetrain.put(new Spot(0, 0, 1), Part.belt(Side.WEST, false));
		drivetrain.settle(0);
		assertEquals(16, drivetrain.train(new Spot(0, 0, 1)).speedAt(new Spot(0, 0, 1)));
	}
}
