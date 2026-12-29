package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.barnacle.TongueLash;
import com.vailor.encore.domain.barnacle.TongueLash.Stage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.barnacle.Barnacle;
import com.vailor.encore.infrastructure.barnacle.BarnacleTongue;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BarnacleTest {
	private static final double ARM = 3;

	private static Barnacle inATank(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SAND);
		Scene.fill(helper, 0, 1, 0, 7, 6, 7, Blocks.WATER);
		return helper.spawn(EncoreContent.BARNACLE, new Vec3(1.5, 1, 1.5));
	}

	private static double apart(Barnacle barnacle, TestPlayer player) {
		return player.getBoundingBox().getCenter().distanceTo(barnacle.mouth());
	}

	private static boolean isBitten(TestPlayer player) {
		return player.getLastDamageSource() != null && player.getLastDamageSource().getEntity() instanceof Barnacle;
	}

	@GameTest(padding = 24, maxTicks = 500)
	public void whoDoesNothingIsPulledInBittenOnceAndLetGo(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 3, 6.5);
		int[] gaped = {0};
		double[] caughtAt = {0};
		helper.onEachTick(() -> {
			gaped[0] += barnacle.stage() == Stage.GAPES ? 1 : 0;
			if (barnacle.stage() == Stage.HOLDS) {
				check(helper, gaped[0] >= TongueLash.TICKS_TO_GAPE - 2, "Only " + gaped[0] + " ticks of warning");
				caughtAt[0] = Math.max(caughtAt[0], apart(barnacle, player));
			}
		});
		helper.succeedWhen(() -> {
			check(helper, isBitten(player), "Not bitten");
			check(helper, player.isAlive() && barnacle.stage() != Stage.HOLDS, "It does not let go");
			check(helper, caughtAt[0] > 4 && apart(barnacle, player) < 3, "It was not pulled: from " + caughtAt[0] + " to " + apart(barnacle, player));
			barnacle.discard();
			player.leave();
		});
	}

	/** With nothing but their arms and legs. */
	@GameTest(padding = 24, maxTicks = 500)
	public void whoSwimsAwayIsNotDrawnIn(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 4.5, 3, 4.5);
		double[] from = {0};
		int[] held = {0};
		helper.onEachTick(() -> {
			if (barnacle.stage() == Stage.HOLDS) {
				if (held[0]++ == 0) {
					from[0] = apart(barnacle, player);
				}
				player.setYRot(-45);
				player.zza = 1;
				check(helper, apart(barnacle, player) > from[0] - 0.7, "Drawn in from " + from[0] + " to " + apart(barnacle, player));
			}
		});
		helper.succeedWhen(() -> {
			check(helper, held[0] >= TongueLash.HOLDS_FOR - 5 && barnacle.stage() != Stage.HOLDS, "Held for " + held[0] + " ticks so far");
			check(helper, apart(barnacle, player) > from[0], "No farther away than before");
			check(helper, !isBitten(player), "Bitten all the same");
			barnacle.discard();
			player.leave();
		});
	}

	@GameTest(padding = 24, maxTicks = 500)
	public void oneBlowOfAStoneSwordCutsTheTongue(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 3, 6.5);
		Scene.hold(player, new ItemStack(Items.STONE_SWORD));
		int[] held = {0};
		helper.onEachTick(() -> {
			if (barnacle.stage() == Stage.HOLDS && ++held[0] == 10) {
				BarnacleTongue tongue = helper.getEntities(EncoreContent.BARNACLE_TONGUE).getFirst();
				check(helper, tongue.getBoundingBox().distanceToSqr(player.getEyePosition()) < ARM * ARM, "Out of reach");
				player.attack(tongue);
				check(helper, barnacle.stage() != Stage.HOLDS || barnacle.caught() == null, "Not cut");
			}
		});
		helper.succeedWhen(() -> {
			check(helper, held[0] >= 10 && barnacle.stage() == Stage.RESTS, "Not over yet");
			check(helper, helper.getEntities(EncoreContent.BARNACLE_TONGUE).isEmpty(), "The tongue still floats there");
			check(helper, !isBitten(player) && Scene.has(player, "cut_barnacle_tongue"), "Bitten, or no advancement");
			barnacle.discard();
			player.leave();
		});
	}

	@GameTest(padding = 24, maxTicks = 500)
	public void aWallInBetweenTearsIt(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 3, 6.5);
		int[] sinceWall = {-1};
		helper.onEachTick(() -> {
			if (sinceWall[0] < 0 && barnacle.stage() == Stage.HOLDS) {
				Scene.fill(helper, 4, 1, 0, 4, 7, 7, Blocks.STONE);
				sinceWall[0] = 0;
			} else if (sinceWall[0] >= 0) {
				sinceWall[0]++;
				check(helper, sinceWall[0] < 3 || barnacle.stage() != Stage.HOLDS && barnacle.stage() != Stage.SHOOTS, "It pulls through a wall");
			}
		});
		helper.succeedWhen(() -> {
			check(helper, sinceWall[0] > 160, "Waiting whether it tries again");
			check(helper, !isBitten(player) && helper.relativeVec(player.position()).x > 5, "Pulled through the wall");
			barnacle.discard();
			player.leave();
		});
	}

	@GameTest(padding = 24, maxTicks = 500)
	public void steppingAsideAtTheLastMomentIsEnough(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 3, 4.5);
		int[] gaped = {0};
		helper.onEachTick(() -> {
			if (barnacle.stage() == Stage.GAPES && ++gaped[0] == TongueLash.TICKS_TO_GAPE - TongueLash.AIMS_BEFORE + 2) {
				Vec3 aside = helper.absoluteVec(new Vec3(6.5, 3, 6.5));
				player.teleportTo(aside.x, aside.y, aside.z);
			}
			check(helper, barnacle.stage() != Stage.HOLDS, "Caught");
		});
		helper.succeedWhen(() -> {
			check(helper, gaped[0] > TongueLash.TICKS_TO_GAPE - 5 && barnacle.stage() == Stage.RESTS, "Not over yet");
			barnacle.discard();
			player.leave();
		});
	}

	@GameTest(padding = 24, maxTicks = 500)
	public void killingItLetsGo(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 3, 6.5);
		boolean[] killed = {false};
		helper.onEachTick(() -> {
			if (!killed[0] && barnacle.stage() == Stage.HOLDS && barnacle.caught() != null) {
				killed[0] = true;
				barnacle.discard();
			}
		});
		helper.succeedWhen(() -> {
			check(helper, killed[0], "It has not caught anyone yet");
			check(helper, helper.getEntities(EncoreContent.BARNACLE_TONGUE).isEmpty(), "Its tongue outlives it");
			player.leave();
		});
	}

	/** All of it lies in the test's own ground: past that may lie a chunk where nothing moves. */
	private static void longTank(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 2, 17, 0, 5, Blocks.SAND);
		Scene.fill(helper, 0, 1, 2, 17, 4, 5, Blocks.WATER);
	}

	/** Between two lashes it closes in, but no nearer than its tongue needs. */
	@GameTest(structure = FIELD, padding = 40, maxTicks = 300)
	public void itSwimsAfterSomeoneFarAway(GameTestHelper helper) {
		longTank(helper);
		Barnacle barnacle = helper.spawn(EncoreContent.BARNACLE, new Vec3(1, 2, 4));
		TestPlayer player = TestPlayer.join(helper, 16, 2, 4);
		double from = barnacle.distanceTo(player);
		helper.succeedWhen(() -> {
			check(helper, barnacle.stage() == Stage.RESTS && barnacle.distanceTo(player) < from - 3, "It " + barnacle.stage() + ", from " + from + " to " + barnacle.distanceTo(player));
			check(helper, barnacle.isInWater(), "Out of the water");
			barnacle.discard();
			player.leave();
		});
	}

	/** Whoever swims for their life gets away from it, whoever dawdles does not. Three lanes, with walls no one sees through. */
	@GameTest(structure = FIELD, padding = 40, maxTicks = 400)
	public void itIsFasterThanADawdlerAndSlowerThanASprinter(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 31, 7, 16, Blocks.STONE);
		for (int z : new int[] {1, 7, 13}) {
			Scene.fill(helper, 0, 1, z, 31, 4, z + 3, Blocks.WATER);
			Scene.fill(helper, 0, 5, z, 31, 7, z + 3, Blocks.AIR);
		}
		Barnacle barnacle = helper.spawn(EncoreContent.BARNACLE, new Vec3(1, 2, 3));
		TestPlayer bait = TestPlayer.join(helper, 16, 2, 3);
		TestPlayer sprinter = TestPlayer.join(helper, 1, 2, 9);
		TestPlayer dawdler = TestPlayer.join(helper, 1, 2, 15);
		List<Entity> racers = List.of(dawdler, barnacle, sprinter);
		int[] ticks = {0};
		int[] in = new int[3];
		int[] out = new int[3];
		double[] first = new double[3];
		double[] pace = new double[3];
		helper.onEachTick(() -> {
			ticks[0]++;
			// Always just out of reach of its tongue, so that it does nothing but follow.
			Vec3 ahead = helper.absoluteVec(new Vec3(Math.min(helper.relativeVec(barnacle.position()).x + 15, 30.5), 2, 3));
			bait.teleportTo(ahead.x, ahead.y, ahead.z);
			for (TestPlayer swimmer : List.of(sprinter, dawdler)) {
				swimmer.setYRot(-90);
				swimmer.setXRot(0);
				swimmer.zza = 1;
				swimmer.setSprinting(swimmer == sprinter);
			}
			for (int i = 0; i < 3; i++) {
				double x = helper.relativeVec(racers.get(i).position()).x;
				if (in[i] == 0 && x >= 4) {
					in[i] = ticks[0];
					first[i] = x;
				} else if (in[i] > 0 && out[i] == 0 && x >= first[i] + 10) {
					out[i] = ticks[0];
					pace[i] = (x - first[i]) / (out[i] - in[i]) * 20;
				}
			}
			check(helper, out[1] > 0 || barnacle.stage() == Stage.RESTS, "It lashes instead of following");
			check(helper, out[2] > 0 || in[2] == 0 || sprinter.isSwimming(), "The sprinter does not swim");
		});
		helper.succeedWhen(() -> {
			String paces = "Blocks a second: dawdler " + pace[0] + ", barnacle " + pace[1] + ", sprinter " + pace[2];
			check(helper, out[0] > 0 && out[1] > 0 && out[2] > 0, "Not there yet. " + paces);
			System.out.println("PACES " + paces);
			check(helper, pace[0] * 1.2 < pace[1] && pace[1] > pace[2] * 0.82 && pace[1] < pace[2] * 0.93, paces);
			barnacle.discard();
			racers.stream().filter(TestPlayer.class::isInstance).forEach(swimmer -> ((TestPlayer) swimmer).leave());
			bait.leave();
		});
	}

	/** The gape is a fair warning only if it comes no nearer meanwhile. A block that changes nearby makes the game look for the way again. */
	@GameTest(structure = FIELD, padding = 40, maxTicks = 300)
	public void itStopsToGapeWhateverChangesAroundIt(GameTestHelper helper) {
		longTank(helper);
		Barnacle barnacle = helper.spawn(EncoreContent.BARNACLE, new Vec3(1, 2, 4));
		TestPlayer player = TestPlayer.join(helper, 16, 2, 4);
		int[] ticks = {0, 0, 0};
		helper.onEachTick(() -> {
			helper.setBlock(new BlockPos(8, 6, 4), ticks[0]++ % 2 == 0 ? Blocks.STONE : Blocks.AIR);
			if (barnacle.stage() == Stage.GAPES) {
				ticks[1]++;
				ticks[2] += barnacle.getNavigation().isDone() ? 0 : 1;
			}
		});
		helper.succeedWhen(() -> {
			check(helper, ticks[1] > 0 && barnacle.stage() != Stage.GAPES && barnacle.stage() != Stage.RESTS, "It " + barnacle.stage() + ", gaped for " + ticks[1] + " ticks so far, swam on for " + ticks[2]);
			check(helper, ticks[2] <= 2, "It swam on for " + ticks[2] + " ticks of its gape");
			barnacle.discard();
			player.leave();
		});
	}

	@GameTest(padding = 24, maxTicks = 260)
	public void aBoatIsSafe(GameTestHelper helper) {
		Barnacle barnacle = inATank(helper);
		TestPlayer player = TestPlayer.join(helper, 5.5, 6.5, 5.5);
		Entity boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(5.5, 6.6, 5.5));
		check(helper, player.startRiding(boat, true, false), "Not on board");
		helper.onEachTick(() -> check(helper, barnacle.stage() == Stage.RESTS, "It goes for a boat"));
		helper.runAfterDelay(240, () -> {
			check(helper, player.isPassenger(), "Fell overboard");
			boat.discard();
			barnacle.discard();
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 60, maxTicks = 420)
	public void itBreathesWaterAndLivesInDeepSeasOnly(GameTestHelper helper) {
		for (var sea : List.of(Biomes.DEEP_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.DEEP_FROZEN_OCEAN)) {
			check(helper, Scene.spawnsIn(helper, EncoreContent.BARNACLE, MobCategory.MONSTER, sea), "Not in " + sea);
		}
		check(helper, !Scene.spawnsIn(helper, EncoreContent.BARNACLE, MobCategory.MONSTER, Biomes.OCEAN), "In shallow seas too");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.BARNACLE, MobCategory.MONSTER, Biomes.RIVER), "In rivers too");
		Barnacle barnacle = inATank(helper);
		check(helper, !Barnacle.canSpawn(EncoreContent.BARNACLE, helper.getLevel(), EntitySpawnReason.NATURAL, helper.absolutePos(new BlockPos(5, 3, 5)),
				helper.getLevel().getRandom()), "Not deep, and yet it would appear");
		Vec3 start = barnacle.position();
		double[] farthest = {0};
		helper.onEachTick(() -> {
			// Far from any player the game lets its creatures rest. This one is to be seen as a diver would see it.
			barnacle.setNoActionTime(0);
			farthest[0] = Math.max(farthest[0], barnacle.position().distanceTo(start));
			// The sea of this world is far below, so it counts as too high up already.
			check(helper, barnacle.getY() < start.y + 1, "It rises to where people paddle");
		});
		helper.runAfterDelay(400, () -> {
			check(helper, barnacle.getHealth() == barnacle.getMaxHealth() && barnacle.getAirSupply() == barnacle.getMaxAirSupply(), "It drowns");
			check(helper, farthest[0] > 1, "It does not swim about: " + farthest[0]);
			barnacle.discard();
			helper.succeed();
		});
	}
}
