package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.NIGHT;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Getting there: past each other, past walls and past neighbours who would like a chat. */
public final class WayGameTest {
	/** A passage one block wide, with three people coming from each end. Stairs and doorways are no wider. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 700)
	public void peopleSqueezePastEachOther(GameTestHelper helper) {
		TestTown.field(helper);
		for (int x = 14; x <= 26; x++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(x, y, 19), Blocks.STONE_BRICKS);
				helper.setBlock(new BlockPos(x, y, 21), Blocks.STONE_BRICKS);
			}
			helper.setBlock(new BlockPos(x, 3, 20), Blocks.STONE_BRICKS);
		}
		List<Settler> eastward = new ArrayList<>(), westward = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			eastward.add(helper.spawn(KingdomContent.SETTLER, new BlockPos(11 - i, 1, 20)));
			westward.add(helper.spawn(KingdomContent.SETTLER, new BlockPos(29 + i, 1, 20)));
		}
		Vec3 east = helper.absoluteVec(new Vec3(33.5, 1, 20.5)), west = helper.absoluteVec(new Vec3(7.5, 1, 20.5));
		helper.onEachTick(() -> {
			eastward.forEach(who -> send(who, east));
			westward.forEach(who -> send(who, west));
		});
		double fromEast = helper.absoluteVec(new Vec3(27.5, 0, 0)).x, fromWest = helper.absoluteVec(new Vec3(13.5, 0, 0)).x;
		helper.succeedWhen(() -> {
			helper.assertTrue(eastward.stream().allMatch(who -> who.getX() > fromEast), "stuck on the way east: " + eastward.stream().map(who -> who.position().toString()).toList());
			helper.assertTrue(westward.stream().allMatch(who -> who.getX() < fromWest), "stuck on the way west: " + westward.stream().map(who -> who.position().toString()).toList());
		});
	}

	private static void send(Settler who, Vec3 to) {
		if (who.getNavigation().isDone() && who.position().distanceTo(to) > 3) {
			who.getNavigation().moveTo(to.x, to.y, to.z, 0.7);
		}
	}

	/** Whoever has something to do and is not lonely is left to it, however lonely the others are. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1900)
	public void neighboursDoNotKeepAWorkerFromTheJob(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(30, 1, 16), "hard_working");
			t.until(400, () -> {
				helper.assertTrue(TestTown.is(farmer, Activity.WORK), "not at work: " + TestTown.about(farmer));
				List<Settler> idle = List.of(t.settle(new BlockPos(29, 1, 15), "talkative"), t.settle(new BlockPos(29, 1, 18), "talkative"));
				int[] chatted = new int[1];
				t.each(() -> {
					farmer.subject().orElseThrow().setNeeds(new Needs(0.9, 0.9, 0.8, 1, 0.5));
					for (Settler who : idle) {
						who.subject().map(Subject::needs).filter(needs -> needs.company() > 0.2)
								.ifPresent(needs -> who.subject().orElseThrow().setNeeds(new Needs(0.9, 0.9, 0.1, 1, 0.9)));
					}
					chatted[0] += TestTown.is(farmer, Activity.TALK) ? 1 : 0;
				});
				// Twenty blocks of wheat are more than a minute's work.
				t.after(700, () -> {
					helper.assertValueEqual(chatted[0], 0, "ticks the farmer was kept from the wheat");
					t.finish();
				});
			});
		});
	}

	/** A bed behind a new wall. They try, and then do something else instead of standing at the wall all night. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1900)
	public void nobodyWaitsForeverAtAWall(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(20, 10, 1);
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(12, 1, 12), "hard_working");
			Spot at = who.subject().orElseThrow().bed().spot();
			BlockPos bed = new BlockPos(at.x(), at.y(), at.z());
			for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-2, 0, -2), bed.offset(2, 2, 2))) {
				boolean around = Math.abs(pos.getX() - bed.getX()) == 2 || Math.abs(pos.getZ() - bed.getZ()) == 2;
				if (around && t.level().getBlockState(pos).isAir()) {
					t.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
				}
			}
			int[] tried = new int[1];
			t.each(() -> tried[0] += TestTown.is(who, Activity.SLEEP) ? 1 : 0);
			t.until(1600, () -> {
				helper.assertTrue(tried[0] > 100, "did not try for long: " + tried[0]);
				// Through the wall of the house the bed is within reach from outside. That is odd, but it is no waiting.
				helper.assertTrue(who.isSleeping() || !TestTown.is(who, Activity.SLEEP), "still at the wall: " + TestTown.about(who));
				t.finish();
			});
		});
	}

	/** Shut in, with home round two corners: as the crow flies it is always nearer than along the ground, and that is no progress. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1300)
	public void nobodyWaitsForeverBehindAWall(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(30, 30, 1);
		t.ready(() -> {
			for (BlockPos pos : BlockPos.betweenClosed(8, 1, 8, 12, 4, 12)) {
				boolean around = pos.getX() == 8 || pos.getX() == 12 || pos.getZ() == 8 || pos.getZ() == 12;
				helper.setBlock(pos, around ? Blocks.STONE : Blocks.AIR);
			}
			Settler who = t.settle(new BlockPos(10, 1, 10), "hard_working");
			t.until(200, () -> {
				helper.assertTrue(TestTown.is(who, Activity.SLEEP), "does not want to go to bed: " + TestTown.about(who));
				// For a good while, and not only for a glance at something else.
				int[] otherwise = new int[1];
				t.each(() -> otherwise[0] = TestTown.is(who, Activity.SLEEP) ? 0 : otherwise[0] + 1);
				t.until(800, () -> {
					helper.assertTrue(otherwise[0] >= 60, "still at the wall: " + TestTown.about(who));
					t.finish();
				});
			});
		});
	}

	/** Someone lies hurt behind a wall. The other tries, says so, gets on with things, and comes back when the wall is gone. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2600)
	public void aHelperGivesUpUntilTheWallIsGone(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.ready(() -> {
			for (BlockPos pos : BlockPos.betweenClosed(16, 1, 16, 22, 4, 22)) {
				boolean inside = Math.abs(pos.getX() - 19) <= 0 && Math.abs(pos.getZ() - 19) <= 0 && pos.getY() < 3;
				helper.setBlock(pos, inside ? Blocks.AIR : Blocks.STONE);
			}
			Settler hurt = t.settle(new BlockPos(19, 1, 19), "hard_working"), other = t.settle(new BlockPos(19, 1, 27), "kind");
			HarmGameTest.strikeDown(helper, hurt);
			boolean[] said = new boolean[1];
			t.each(() -> said[0] |= other.speech().filter(words -> words.getString().contains(hurt.subject().orElseThrow().name().given())).isPresent());
			t.until(100, () -> {
				helper.assertTrue(TestTown.is(other, Activity.HELP), "does not even try: " + TestTown.about(other));
				t.until(700, () -> {
					helper.assertFalse(TestTown.is(other, Activity.HELP), "still at the wall: " + TestTown.about(other));
					helper.assertTrue(said[0], "gave up without a word");
					int[] tries = new int[1];
					boolean[] open = new boolean[1];
					t.each(() -> tries[0] += !open[0] && TestTown.is(other, Activity.HELP) ? 1 : 0);
					t.after(900, () -> {
						helper.assertValueEqual(tries[0], 0, "ticks spent trying again though nothing changed");
						open[0] = true;
						for (BlockPos pos : BlockPos.betweenClosed(19, 1, 20, 19, 2, 22)) {
							t.level().setBlockAndUpdate(helper.absolutePos(pos), Blocks.AIR.defaultBlockState());
						}
						// The last of them by the ruler's own hand, which is what counts.
						helper.setBlock(new BlockPos(19, 3, 22), Blocks.DIRT);
						t.ruler.gameMode.destroyBlock(helper.absolutePos(new BlockPos(19, 3, 22)));
						t.until(600, () -> {
							helper.assertFalse(hurt.isDown(), "nobody came though the way is free: " + TestTown.about(other));
							t.finish();
						});
					});
				});
			});
		});
	}

	/** A tower goes up where two people stand, one of them lying hurt. Nobody could ever get to them in there. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 300)
	public void nobodyIsLeftInsideAWall(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler well = t.settle(new BlockPos(21, 1, 21), "hard_working"), hurt = t.settle(new BlockPos(22, 1, 22), "hard_working");
		hurt.hurtServer(t.level(), t.level().damageSources().generic(), 1000);
		helper.assertTrue(hurt.isDown(), "not lying hurt");
		BlockPos.betweenClosed(20, 1, 20, 23, 9, 23).forEach(pos -> helper.setBlock(pos, Blocks.COBBLESTONE));
		double floor = helper.absoluteVec(new Vec3(0, 1, 0)).y;
		t.after(60, () -> {
			for (Settler who : List.of(well, hurt)) {
				helper.assertTrue(who.isAlive() && !who.isInWall(), "still in there: " + TestTown.about(who));
				helper.assertTrue(Math.abs(who.getY() - floor) < 0.1, "not on the ground: " + TestTown.about(who));
			}
			t.finish();
		});
	}

	/** Home is where they like to be after dark, and in the end that means in bed. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:night", padding = APART, skyAccess = true, maxTicks = 6000)
	public void theFearfulGoToBedToo(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(14, 1, 14), "afraid_of_dark", "homebody");
			t.until(5500, () -> {
				helper.assertTrue(who.isSleeping(), "still up: " + TestTown.about(who));
				t.finish();
			});
		});
	}
}
