package com.vailor.refrain.gametest;

import static com.vailor.refrain.gametest.Scene.check;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Interest;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Watchers;
import com.vailor.refrain.infrastructure.Wild;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Gray allays and those they watch, each test in a cave of its own. A villager without a will stands in for the elf, and is walked about by the test. */
public final class WatchTest {
	private static final String WILD = "vailor_refrain_test:wild";
	private static final double PACE = .1;

	/** A cave with somebody in it, so that it is awake. */
	private static final class Cave {
		final GameTestHelper helper;
		final ServerLevel level;
		final Vec3 at;
		final TestPlayer player;
		final List<LivingEntity> others = new ArrayList<>();

		Cave(GameTestHelper helper, int stretch, int half) {
			this.helper = helper;
			level = Scene.land(helper, "deep");
			at = new Vec3(10_000.5 + 1000 * stretch, 0, .5);
			player = TestPlayer.join(level, at.add(-half + 1, 0, -half + 1));
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-half, 0, -half), BlockPos.containing(at).offset(half, 5, half))) {
				level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
			}
		}

		GameTestSequence begin() {
			return helper.startSequence().thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(BlockPos.containing(at)), "asleep"));
		}

		Villager villager(double x, double z) {
			Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
			villager.snapTo(at.add(x, 0, z));
			villager.setNoAi(true);
			level.addFreshEntity(villager);
			others.add(villager);
			return villager;
		}

		Allay gray(double x, double z) {
			return Scene.allay(level, at.add(x, 1, z), Color.GRAY);
		}

		void end() {
			others.forEach(LivingEntity::discard);
			Scene.allays(level, at, 60).forEach(Allay::discard);
			player.leave();
		}
	}

	private static void hold(LivingEntity whom, boolean something) {
		whom.setItemInHand(InteractionHand.MAIN_HAND, something ? new ItemStack(Items.WHEAT) : ItemStack.EMPTY);
	}

	private static void swing(LivingEntity whom) {
		whom.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
	}

	/** To and fro, eight blocks each way. */
	private static void walk(LivingEntity whom, Vec3 from, long tick) {
		double along = tick * PACE % 16;
		whom.setPos(from.add(along < 8 ? along : 16 - along, 0, 0));
	}

	private static double off(Allay allay, LivingEntity whom) {
		return allay.position().subtract(whom.position()).horizontalDistance();
	}

	/** From -1 to 1. While it flies somewhere it can only turn its head so far. */
	private static double looksAt(Allay allay, LivingEntity whom) {
		return Vec3.directionFromRotation(allay.getXRot(), allay.getYHeadRot()).dot(whom.getEyePosition().subtract(allay.getEyePosition()).normalize());
	}

	private static boolean isUp(Allay allay) {
		var cheer = allay.getAttached(Colors.CHEER);
		return cheer != null && cheer.isUp();
	}

	@GameTest(environment = WILD, maxTicks = 4500)
	public void goesToWhoWorksWatchesAndLosesInterest(GameTestHelper helper) {
		var cave = new Cave(helper, 0, 13);
		var gray = new Allay[1];
		var villager = new Villager[1];
		int[] good = new int[4];
		cave.begin().thenExecute(() -> {
			gray[0] = cave.gray(-9, 6);
			villager[0] = cave.villager(-4, 0);
			hold(villager[0], true);
		}).thenExecuteFor(200, () -> walk(villager[0], cave.at.add(-4, 0, 0), helper.getTick()))
				.thenExecuteFor(600, () -> {
					walk(villager[0], cave.at.add(-4, 0, 0), helper.getTick());
					double off = off(gray[0], villager[0]), above = gray[0].getY() - villager[0].getY();
					good[0] += off > 1.2 && off < 5 && above > .4 && above < 3.2 ? 1 : 0;
					good[1] += looksAt(gray[0], villager[0]) > .5 ? 1 : 0;
					good[2] += isUp(gray[0]) ? 1 : 0;
					good[3] += Watchers.watched(gray[0]) == villager[0] ? 1 : 0;
				}).thenExecute(() -> {
					LoggerFactory.getLogger("Watch").info("WATCH of 600 ticks {} in place, {} with its eyes on it, {} cheered, {} watching", good[0], good[1], good[2], good[3]);
					check(helper, good[3] == 600 && good[0] > 540 && good[1] > 500 && good[2] > 540, "of 600 ticks in place " + good[0] + ", eyes on it " + good[1] + ", cheered " + good[2] + ", watching " + good[3]);
				}).thenWaitUntil(() -> {
					walk(villager[0], cave.at.add(-4, 0, 0), helper.getTick());
					check(helper, Watchers.watched(gray[0]) == null, "it never has enough");
				}).thenIdle(25).thenExecute(() -> check(helper, !isUp(gray[0]), "it is still cheerful")).thenIdle(200)
				.thenExecute(() -> check(helper, Watchers.watched(gray[0]) == null, "it did not rest"))
				.thenWaitUntil(() -> {
					walk(villager[0], cave.at.add(-4, 0, 0), helper.getTick());
					check(helper, Watchers.watched(gray[0]) == villager[0] && isUp(gray[0]), "it never came back");
				}).thenExecute(cave::end).thenSucceed();
	}

	/** One idle and near, one at work and farther off, one asleep. When the work ends its head sinks again. */
	@GameTest(environment = WILD, maxTicks = 3000)
	public void workIsMoreFunAndSleepersAreLeftAlone(GameTestHelper helper) {
		var cave = new Cave(helper, 1, 13);
		var gray = new Allay[1];
		var them = new Villager[3];
		int[] good = new int[2];
		cave.begin().thenExecute(() -> {
			them[2] = cave.villager(3, 3);
			// Both halves of it, or it breaks sooner or later.
			var bed = Blocks.BED.pick(DyeColor.BROWN).defaultBlockState();
			cave.level.setBlock(them[2].blockPosition().relative(bed.getValue(BedBlock.FACING)), bed.setValue(BedBlock.PART, BedPart.HEAD), 2);
			cave.level.setBlock(them[2].blockPosition(), bed, 2);
			them[2].startSleeping(them[2].blockPosition());
			hold(them[2], true);
			gray[0] = cave.gray(0, 0);
		}).thenExecuteFor(100, () -> {
			swing(them[2]);
			check(helper, them[2].isSleeping(), "it woke up");
			check(helper, Watchers.watched(gray[0]) == null, "it watches a sleeper");
		}).thenExecute(() -> {
			gray[0].snapTo(cave.at.add(0, 1, 0));
			them[0] = cave.villager(2, 0);
			them[1] = cave.villager(-7, 0);
		}).thenWaitUntil(() -> {
			swing(them[1]);
			check(helper, Watchers.watched(gray[0]) != null, "it watches nobody");
		}).thenExecute(() -> check(helper, Watchers.watched(gray[0]) == them[1], "it watches the idle one")).thenWaitUntil(() -> {
			swing(them[1]);
			check(helper, isUp(gray[0]), "it does not cheer up");
		}).thenExecuteFor(50, () -> swing(them[1])).thenExecuteFor(200, () -> {
			swing(them[1]);
			good[0] += looksAt(gray[0], them[1]) > .9 ? 1 : 0;
			good[1] += off(gray[0], them[1]) > 1.6 && off(gray[0], them[1]) < 3.8 ? 1 : 0;
		}).thenExecute(() -> LoggerFactory.getLogger("Watch").info("WATCH standing still, of 200 ticks {} with its eyes on it, {} in place", good[0], good[1])).thenExecute(() -> check(helper, good[0] > 185 && good[1] > 185, "of 200 ticks eyes on it " + good[0] + ", in place " + good[1])).thenIdle(Interest.A_BREATHER + 30)
				.thenExecute(() -> check(helper, !isUp(gray[0]), "nobody works, and it is still cheerful"))
				.thenExecute(cave::end).thenSucceed();
	}

	@GameTest(environment = WILD, maxTicks = 2000)
	public void neverMoreThanTwoWatchOne(GameTestHelper helper) {
		var cave = new Cave(helper, 2, 13);
		List<Allay> gray = new ArrayList<>();
		var villager = new Villager[1];
		int[] most = new int[1];
		double[] nearest = {99};
		cave.begin().thenExecute(() -> {
			villager[0] = cave.villager(-4, 0);
			hold(villager[0], true);
			for (int i = 0; i < 6; i++) {
				gray.add(cave.gray(-5 + 2 * i, 5));
			}
		}).thenExecuteFor(500, () -> {
			walk(villager[0], cave.at.add(-4, 0, 0), helper.getTick());
			List<Allay> watching = gray.stream().filter(allay -> Watchers.watched(allay) != null).toList();
			most[0] = Math.max(most[0], watching.size());
			check(helper, watching.size() <= 2, watching.size() + " watch one");
			if (watching.size() == 2 && watching.stream().allMatch(allay -> off(allay, villager[0]) < 3.5)) {
				nearest[0] = Math.min(nearest[0], watching.get(0).distanceTo(watching.get(1)));
			}
		}).thenExecute(() -> {
			helper.assertValueEqual(most[0], 2, "most that watched");
			check(helper, nearest[0] > .4, "two in one place: " + nearest[0]);
			cave.end();
		}).thenSucceed();
	}

	/** It has a cookie from a player, more of them lie about, and somebody works right beside it. */
	@GameTest(environment = WILD, maxTicks = 3000)
	public void whatItWasAskedForComesFirst(GameTestHelper helper) {
		var cave = new Cave(helper, 3, 8);
		var gray = new Allay[1];
		var villager = new Villager[1];
		boolean[] watchedMeanwhile = new boolean[1];
		cave.begin().thenExecute(() -> {
			cave.player.go(cave.level, cave.at.add(-5, 0, 0));
			gray[0] = cave.gray(-3, 0);
			villager[0] = cave.villager(-2, 3);
			Scene.use(cave.player, gray[0], new ItemStack(Items.COOKIE));
		}).thenWaitUntil(() -> {
			swing(villager[0]);
			check(helper, Watchers.watched(gray[0]) == villager[0] && isUp(gray[0]), "one with a cookie watches nobody");
		}).thenExecute(() -> {
			cave.player.getInventory().clearContent();
			var cookie = new ItemEntity(cave.level, cave.at.x + 6, .1, cave.at.z + 3, new ItemStack(Items.COOKIE, 1), 0, 0, 0);
			cave.level.addFreshEntity(cookie);
		}).thenWaitUntil(() -> {
			swing(villager[0]);
			watchedMeanwhile[0] |= !gray[0].getInventory().isEmpty() && Watchers.watched(gray[0]) != null;
			check(helper, cave.player.getInventory().countItem(Items.COOKIE) == 1, "the cookie was not brought: " + gray[0].position() + " has " + gray[0].getInventory());
		}).thenExecute(() -> {
			check(helper, !watchedMeanwhile[0], "it dawdled on the way");
			check(helper, gray[0].getMainHandItem().is(Items.COOKIE), "its own cookie is gone");
		}).thenWaitUntil(() -> {
			swing(villager[0]);
			check(helper, Watchers.watched(gray[0]) == villager[0], "it did not go back to watching");
		}).thenExecute(cave::end).thenSucceed();
	}

	/** Neither is moved by the other, takes nothing, and somebody who is not worth it is not watched. */
	@GameTest(environment = WILD, maxTicks = 2000)
	public void isInNobodysWay(GameTestHelper helper) {
		var cave = new Cave(helper, 4, 8);
		cave.begin().thenExecute(() -> {
			Villager villager = cave.villager(0, 0);
			Allay gray = cave.gray(.2, 0), pink = Scene.allay(cave.level, cave.at.add(.2, 0, 0), Color.PINK);
			gray.setDeltaMovement(Vec3.ZERO);
			villager.setDeltaMovement(Vec3.ZERO);
			villager.push(gray);
			gray.push(villager);
			check(helper, villager.getDeltaMovement().equals(Vec3.ZERO) && gray.getDeltaMovement().equals(Vec3.ZERO), "they push each other");
			pink.push(villager);
			check(helper, !villager.getDeltaMovement().equals(Vec3.ZERO), "a pink one pushes nobody any more");
			pink.discard();
			villager.discard();
			var cow = EntityTypes.COW.create(cave.level, EntitySpawnReason.COMMAND);
			cow.snapTo(cave.at.add(2, 0, 0));
			cave.level.addFreshEntity(cow);
			cave.others.add(cow);
			hold(cow, true);
			Scene.allay(cave.level, cave.at.add(0, 1, 2), Color.GREEN);
		}).thenExecuteFor(100, () -> Scene.allays(cave.level, cave.at, 20).forEach(allay -> check(helper, Watchers.watched(allay) == null, "a cow is watched")))
				.thenExecute(() -> cave.villager(0, 3)).thenIdle(60)
				.thenExecute(() -> Scene.allays(cave.level, cave.at, 20).forEach(allay -> check(helper, (Watchers.watched(allay) != null) == (Colors.of(allay) == Color.GRAY), Colors.of(allay) + " watches " + Watchers.watched(allay))))
				.thenExecute(cave::end).thenSucceed();
	}

	/** Written down in the middle of it and read again, it is gray, wild at the same place, and goes on. */
	@GameTest(environment = WILD, maxTicks = 2000)
	public void outlivesSavingAndLoading(GameTestHelper helper) {
		var cave = new Cave(helper, 5, 8);
		var gray = new Allay[1];
		var villager = new Villager[1];
		cave.begin().thenExecute(() -> {
			gray[0] = cave.gray(-3, 0);
			gray[0].setAttached(Wild.WILD, new Wild(GlobalPos.of(cave.level.dimension(), BlockPos.containing(cave.at)), cave.level.getGameTime()));
			villager[0] = cave.villager(2, 0);
		}).thenWaitUntil(() -> {
			swing(villager[0]);
			check(helper, isUp(gray[0]), "it watches nobody");
		}).thenExecute(() -> {
			var tag = Scene.save(gray[0]);
			check(helper, !tag.toString().contains("watching"), "whom it watches is written down: " + tag);
			gray[0].discard();
			gray[0] = Scene.load(cave.level, tag);
			Scene.color(helper, gray[0], Color.GRAY, "color after loading");
			check(helper, gray[0].hasAttached(Wild.WILD), "it is wild no more");
			cave.level.addFreshEntity(gray[0]);
		}).thenIdle(25).thenWaitUntil(() -> {
			swing(villager[0]);
			check(helper, Watchers.watched(gray[0]) == villager[0] && isUp(gray[0]), "it forgot all about it");
		}).thenExecute(cave::end).thenSucceed();
	}

	/** A wild one goes along for a while, but not so far that it would count as somebody's. */
	@GameTest(environment = WILD, maxTicks = 3000)
	public void aWildOneDoesNotFollowForEver(GameTestHelper helper) {
		var cave = new Cave(helper, 6, 13);
		var them = new Allay[2];
		var villager = new Villager[1];
		cave.begin().thenExecute(() -> {
			villager[0] = cave.villager(0, 0);
			for (int i = 0; i < 2; i++) {
				them[i] = cave.gray(-3, 3 * i);
				them[i].setAttached(Wild.WILD, new Wild(GlobalPos.of(cave.level.dimension(), BlockPos.containing(cave.at).offset(0, 0, i == 0 ? 20 : Interest.GOES_ALONG + 14))
						, cave.level.getGameTime()));
			}
		}).thenWaitUntil(() -> {
			swing(villager[0]);
			check(helper, isUp(them[0]), "the one near its home watches nobody");
		}).thenExecuteFor(60, () -> check(helper, Watchers.watched(them[1]) == null, "one far from its home goes along"))
				.thenExecute(cave::end).thenSucceed();
	}

	/** Twenty near ten who all work and walk about, beside what the game itself does for them. */
	@GameTest(environment = WILD, maxTicks = 3000)
	public void twentyNearTenCostNextToNothing(GameTestHelper helper) {
		var cave = new Cave(helper, 7, 18);
		List<Villager> villagers = new ArrayList<>();
		List<Allay> gray = new ArrayList<>();
		long[] spent = new long[2];
		int[] watching = new int[1];
		cave.begin().thenExecute(() -> {
			for (int i = 0; i < 10; i++) {
				villagers.add(cave.villager(-4, -15 + 3 * i));
				hold(villagers.getLast(), true);
			}
			for (int i = 0; i < 20; i++) {
				gray.add(cave.gray(-15 + 1.5 * i, i % 2 * 8 - 4));
			}
		}).thenExecuteFor(800, () -> {
			for (int i = 0; i < 10; i++) {
				walk(villagers.get(i), cave.at.add(-4, 0, -15 + 3 * i), helper.getTick() + 13 * i);
			}
			// Once more than the game does: the second look within a tick does the same work.
			long began = System.nanoTime();
			Watchers.tick(cave.level);
			long took = System.nanoTime() - began;
			spent[0] += took;
			spent[1] = Math.max(spent[1], took);
			watching[0] += (int) gray.stream().filter(allay -> Watchers.watched(allay) != null).count();
		}).thenExecute(() -> {
			double each = spent[0] / 800 / 1e6;
			LoggerFactory.getLogger("Cost").info("COST {} ms a tick for 20 gray allays near 10 who work, at most {} ms, {} of them watching", String.format("%.4f", each), String.format("%.2f", spent[1] / 1e6), String.format("%.1f", watching[0] / 800.0));
			check(helper, watching[0] > 800 * 8, "too few watch for this to say anything");
			check(helper, each < .3, "it costs " + each + " ms a tick");
			cave.end();
		}).thenSucceed();
	}
}
