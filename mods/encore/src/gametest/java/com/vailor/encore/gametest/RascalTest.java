package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.rascal.HideAndSeek;
import com.vailor.encore.domain.rascal.HideAndSeek.Stage;
import com.vailor.encore.domain.rascal.HidingPlace;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.rascal.Rascal;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class RascalTest {
	/** Two halves with a wall between them. The way around it is at the far end, if there is one. */
	private static void cave(GameTestHelper helper, boolean open) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		Scene.fill(helper, 4, 1, 0, 4, 4, open ? 5 : 7, Blocks.STONE);
	}

	private static Rascal hidden(GameTestHelper helper, double x, double z) {
		Rascal rascal = helper.spawn(EncoreContent.RASCAL, new Vec3(x, 1, z));
		rascal.setPersistenceRequired();
		return rascal;
	}

	/** Plays its part of the game without the walking. */
	private static void hideAgain(Rascal rascal) {
		HideAndSeek game = rascal.game();
		while (!game.hasTold()) {
			game.tick(true);
		}
		game.run();
		game.arrived();
	}

	private static void findThreeTimes(TestPlayer player, Rascal rascal) {
		for (int i = 0; i < HideAndSeek.FINDS_FOR_PRESENT; i++) {
			if (i > 0) {
				hideAgain(rascal);
			}
			rascal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		}
	}

	private static int presents(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM).size();
	}

	@GameTest(padding = 32, maxTicks = 200)
	public void onlyLookingAtItFindsIt(GameTestHelper helper) {
		cave(helper, true);
		Rascal rascal = hidden(helper, 1.5, 1.5);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 4.5);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, player.position().add(0, 1, 5));
		helper.runAfterDelay(60, () -> {
			check(helper, rascal.game().findsOf(player.getUUID()) == 0, "Found by someone who looks away");
			player.lookAt(EntityAnchorArgument.Anchor.EYES, rascal.getEyePosition());
		});
		helper.runAfterDelay(80, () -> {
			check(helper, rascal.game().findsOf(player.getUUID()) == 1, "Not found by looking at it");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 3000)
	public void itPointsThenWalksToWhereItCanBeReached(GameTestHelper helper) {
		cave(helper, true);
		Rascal rascal = hidden(helper, 1.5, 2.5);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 1.5);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, rascal.getEyePosition());
		int[] told = {0};
		boolean[] ran = {false};
		Vec3[] last = {rascal.position()};
		helper.onEachTick(() -> {
			check(helper, rascal.position().distanceTo(last[0]) < 1, "It vanished from one place to another");
			last[0] = rascal.position();
			Stage stage = rascal.game().stage();
			if (stage == Stage.TELLS) {
				told[0]++;
			} else if (stage == Stage.RUNS && !ran[0]) {
				ran[0] = true;
				check(helper, told[0] >= HideAndSeek.TICKS_TO_TELL - 1, "It ran after only " + told[0] + " ticks of warning");
			}
		});
		helper.succeedWhen(() -> {
			check(helper, ran[0] && rascal.game().stage() == Stage.HIDES && rascal.game().isFreshlyHidden(), "Not hidden again");
			check(helper, player.distanceTo(rascal) > HidingPlace.NEAREST - 1 && !player.hasLineOfSight(rascal), "It hides in plain sight");
			var way = rascal.getNavigation().createPath(player, 1);
			check(helper, way != null && way.canReach(), "No way from the player to its place");
			player.leave();
		});
	}

	@GameTest(padding = 32, maxTicks = 700)
	public void withNoFairPlaceItStays(GameTestHelper helper) {
		cave(helper, false);
		Rascal rascal = hidden(helper, 1.5, 2.5);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 1.5);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, rascal.getEyePosition());
		helper.onEachTick(() -> check(helper, rascal.game().stage() != Stage.RUNS, "It ran to where nobody can follow"));
		helper.runAfterDelay(600, () -> {
			check(helper, rascal.game().findsOf(player.getUUID()) == 1, "Found " + rascal.game().findsOf(player.getUUID()) + " times without moving");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 100)
	public void onePresentFromEachAndOneADay(GameTestHelper helper) {
		cave(helper, true);
		TestPlayer anna = TestPlayer.join(helper, 1.5, 1, 1.5);
		TestPlayer ben = TestPlayer.join(helper, 6.5, 1, 1.5);
		Rascal first = hidden(helper, 1.5, 3.5);
		findThreeTimes(anna, first);
		check(helper, first.game().stage() == Stage.DONE && presents(helper) == 1, presents(helper) + " presents for the first three finds");
		check(helper, Scene.has(anna, "find_rascal"), "No advancement");
		first.interact(ben, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, presents(helper) == 1 && first.game().findsOf(ben.getUUID()) == 0, "It has only one present");

		Rascal second = hidden(helper, 2.5, 5.5);
		findThreeTimes(anna, second);
		check(helper, presents(helper) == 1 && second.game().stage() == Stage.TELLS, "A second present on the same day");
		hideAgain(second);
		findThreeTimes(ben, second);
		check(helper, presents(helper) == 2 && second.game().stage() == Stage.DONE, "The present it kept was not for the next player");
		anna.leave();
		ben.leave();
		helper.succeed();
	}

	@GameTest(padding = 32)
	public void presentsAreWorthHaving(GameTestHelper helper) {
		cave(helper, true);
		Rascal rascal = hidden(helper, 1.5, 1.5);
		int[] tools = {0};
		int rolls = 200;
		for (int i = 0; i < rolls; i++) {
			int[] stacks = {0};
			rascal.dropFromGiftLootTable(helper.getLevel(), Rascal.PRESENT, (level, present) -> {
				stacks[0]++;
				check(helper, !present.isEmpty(), "An empty present");
				tools[0] += present.isEnchanted() && present.isDamaged() ? 1 : 0;
			});
			check(helper, stacks[0] == 1, stacks[0] + " things in one present");
		}
		check(helper, tools[0] > 40 && tools[0] < 140, tools[0] + " of " + rolls + " presents are worn enchanted tools");
		helper.succeed();
	}

	@GameTest(padding = 32)
	public void theGameIsSavedAndHittingItCosts(GameTestHelper helper) {
		cave(helper, true);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 1.5);
		Rascal rascal = hidden(helper, 1.5, 3.5);
		check(helper, rascal.removeWhenFarAway(1_000_000), "Unfound, it may go");
		rascal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		hideAgain(rascal);
		check(helper, !rascal.removeWhenFarAway(1_000_000), "It leaves in the middle of a game");
		Rascal loaded = Scene.saveAndLoad(helper, rascal);
		check(helper, loaded.game().findsOf(player.getUUID()) == 1 && loaded.game().isFreshlyHidden(), "The game is forgotten");
		loaded.game().foundBy(player.getUUID());
		Rascal again = Scene.saveAndLoad(helper, loaded);
		check(helper, again.game().findsOf(player.getUUID()) == 2 && !again.game().isFreshlyHidden(), "Loading it lets one find count twice");

		rascal.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
		check(helper, rascal.game().findsOf(player.getUUID()) == 0, "It does not mind being hit");
		player.leave();
		helper.succeed();
	}

	@GameTest(padding = 80, maxTicks = 100)
	public void itLivesDeepDownAndAlone(GameTestHelper helper) {
		check(helper, Scene.spawnsIn(helper, EncoreContent.RASCAL, MobCategory.AMBIENT, Biomes.PLAINS), "Not under plains");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.RASCAL, MobCategory.AMBIENT, Biomes.NETHER_WASTES), "In the Nether");
		Scene.fill(helper, 0, 5, 0, 7, 5, 7, Blocks.STONE);
		BlockPos plot = helper.absolutePos(new BlockPos(3, 1, 3));
		BlockPos deep = plot.atY(-20);
		helper.runAfterDelay(20, () -> {
			check(helper, mayAppear(helper, deep), "It cannot appear below zero");
			check(helper, plot.getY() < 0 || !mayAppear(helper, plot), "It appears above zero");
			Rascal rascal = hidden(helper, 3.5, 3.5);
			rascal.snapTo(Vec3.atBottomCenterOf(deep.offset(10, 0, 0)));
			check(helper, !mayAppear(helper, deep), "Two in one place");
			rascal.discard();
			helper.succeed();
		});
	}

	private static boolean mayAppear(GameTestHelper helper, BlockPos spot) {
		return SpawnPlacements.checkSpawnRules(EncoreContent.RASCAL, helper.getLevel(), EntitySpawnReason.NATURAL, spot, helper.getLevel().getRandom());
	}
}
