package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.river.Alligator;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** The death roll: who can be held, how it ends, and that nothing is left behind when it does. */
public final class GrabTest {
	private static Alligator alligator(GameTestHelper helper) {
		return fed(spawn(helper, RiverAnimals.ALLIGATOR, 12.5, 4, 11.5));
	}

	private static TestPlayer player(GameTestHelper helper) {
		return TestPlayer.join(helper, 10.5, 4, 11.5);
	}

	private static void checkFree(GameTestHelper helper, Alligator alligator, LivingEntity victim) {
		check(helper, !alligator.isHolding() && !alligator.isRolling(), "the alligator still holds on");
		check(helper, !alligator.isVehicle() && !victim.isPassenger(), "still joined together");
	}

	private static void grab(GameTestHelper helper, Alligator alligator, LivingEntity victim) {
		check(helper, alligator.deathRoll(victim), "did not take hold");
		check(helper, alligator.isHolding() && victim.getVehicle() == alligator, "does not hold the victim");
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void dragsIntoWaterRollsAndLetsGoByItself(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		float full = player.getHealth();
		boolean[] rolledInWater = {false};
		grab(helper, alligator, player);
		helper.onEachTick(() -> rolledInWater[0] |= alligator.isRolling() && alligator.isInWater() && player.isInWater());
		helper.startSequence()
				.thenWaitUntil(() -> checkFree(helper, alligator, player))
				.thenExecute(() -> {
					check(helper, rolledInWater[0], "never rolled in the water");
					float lost = full - player.getHealth();
					check(helper, player.isAlive() && lost > 0, "the roll should hurt");
					check(helper, lost <= full * 0.4F + 0.01F, "took " + lost + " health, over the limit");
					check(helper, !alligator.deathRoll(player), "grabbed again at once");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 120)
	public void sneakingStrugglesFreeButDoesNotClimbOff(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenExecute(() -> player.sneak(true))
				.thenIdle(6)
				.thenExecute(() -> check(helper, alligator.isHolding() && player.isPassenger(), "one press was enough"))
				.thenExecuteFor(40, () -> player.sneak(helper.getTick() % 4 < 2))
				.thenExecute(() -> {
					checkFree(helper, alligator, player);
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 120)
	public void hittingTheHolderBreaksFree(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> player.attack(alligator))
				.thenIdle(3)
				.thenExecute(() -> check(helper, alligator.isHolding(), "one blow was enough"))
				.thenIdle(15)
				.thenExecute(() -> player.attack(alligator))
				.thenIdle(2)
				.thenExecute(() -> {
					checkFree(helper, alligator, player);
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void victimDiesWhileHeld(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> player.kill(helper.getLevel()))
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, player.isDeadOrDying(), "should be dead");
					checkFree(helper, alligator, player);
					check(helper, alligator.isAlive(), "the alligator is gone too");
					player.leave();
				})
				.thenSucceed();
	}

	/** The game saves a rider together with its mount and removes both. An alligator must not go along. */
	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void victimLogsOutWhileHeld(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(player::leave)
				.thenIdle(3)
				.thenExecute(() -> {
					checkFree(helper, alligator, player);
					check(helper, !alligator.isRemoved(), "the alligator left with the player");
					CompoundTag saved = helper.getLevel().getServer().getPlayerList()
							.loadPlayerData(player.nameAndId()).orElseThrow();
					check(helper, !saved.contains("RootVehicle"), "a second alligator was saved with the player");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void holderDiesWhileHolding(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> alligator.kill(helper.getLevel()))
				.thenIdle(1)
				.thenExecute(() -> {
					checkFree(helper, alligator, player);
					check(helper, player.isAlive(), "the player should live");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void cannotSeizeSomeoneInABoatOrRiding(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		for (Entity mount : new Entity[] {helper.spawn(EntityTypes.OAK_BOAT, new BlockPos(10, 4, 9)),
				helper.spawn(EntityTypes.PIG, new BlockPos(10, 4, 13))}) {
			check(helper, player.startRiding(mount, true, false), "could not get on");
			check(helper, !alligator.deathRoll(player), "pulled someone off a " + mount.getType());
			check(helper, player.getVehicle() == mount && !alligator.isHolding(), "the mount was lost");
			player.stopRiding();
		}
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void creativeAndSpectatorPlayersAreNeverHeld(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		TestPlayer player = player(helper);
		player.setMode(GameType.CREATIVE);
		check(helper, !alligator.deathRoll(player), "seized a creative player");
		player.setMode(GameType.SPECTATOR);
		check(helper, !alligator.deathRoll(player), "seized a spectator");
		player.setMode(GameType.SURVIVAL);
		grab(helper, alligator, player);
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> player.setMode(GameType.CREATIVE))
				.thenIdle(3)
				.thenExecute(() -> {
					checkFree(helper, alligator, player);
					player.leave();
				})
				.thenSucceed();
	}

	/** Dragged through a passage three blocks wide and two high, all stone around it, into roofed water. */
	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void neverSuffocatesInsideBlocks(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 7, 23, Blocks.STONE);
		fill(helper, 10, 4, 11, 16, 5, 13, Blocks.AIR);
		fill(helper, 14, 1, 11, 20, 3, 13, Blocks.WATER);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 11.2, 4, 12.5));
		// Snout against the end wall, so the victim's usual place is inside the stone.
		alligator.snapTo(alligator.position(), 90, 0);
		alligator.setYBodyRot(90);
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 12.5);
		boolean[] rolled = {false};
		grab(helper, alligator, player);
		check(helper, !player.isInWall(), "taken straight into the wall");
		helper.onEachTick(() -> {
			if (player.isRemoved()) {
				return;
			}
			rolled[0] |= alligator.isRolling();
			check(helper, !player.isInWall(), "head in a block at " + helper.relativeVec(player.position()));
		});
		helper.startSequence()
				.thenWaitUntil(() -> checkFree(helper, alligator, player))
				.thenExecute(() -> check(helper, rolled[0], "never rolled"))
				.thenExecute(() -> check(helper, helper.getLevel().noCollision(player), "let go inside a block"))
				.thenIdle(5)
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void savedWhileHoldingWakesUpWithEmptyJaws(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = alligator(helper);
		LivingEntity sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(10, 4, 11));
		grab(helper, alligator, sheep);
		Alligator loaded = saveAndLoad(helper, alligator);
		alligator.discard();
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					check(helper, sheep.isAlive() && !sheep.isPassenger(), "the sheep is stuck");
					helper.getLevel().addFreshEntity(loaded);
					sheep.startRiding(loaded, true, false);
				})
				.thenIdle(3)
				.thenExecute(() -> checkFree(helper, loaded, sheep))
				.thenSucceed();
	}

	/** The set-up for a photograph of the roll: nobody thinks, and the pig hangs in the jaws for four seconds. */
	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void holdsAPigStillEnoughToPhotograph(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 20.5, 2.4, 11.5));
		alligator.setNoAi(true);
		Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(20, 3, 11));
		check(helper, alligator.deathRoll(pig), "did not take hold");
		helper.startSequence()
				.thenIdle(5)
				.thenExecuteFor(70, () -> check(helper, alligator.isRolling() && pig.isAlive() && pig.getVehicle() == alligator, "let go too soon"))
				.thenWaitUntil(() -> checkFree(helper, alligator, pig))
				.thenSucceed();
	}
}
