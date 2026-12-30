package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.desert.Beetle;
import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.desert.DesertFood;
import com.vailor.wilds.infrastructure.desert.Lizard;
import com.vailor.wilds.infrastructure.desert.Rattlesnake;
import com.vailor.wilds.infrastructure.desert.Roadrunner;
import com.vailor.wilds.infrastructure.desert.Scorpion;
import com.vailor.wilds.infrastructure.desert.Snail;
import com.vailor.wilds.infrastructure.kit.Keeping;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The desert, and small life anywhere. The ground is at height 1. */
public final class DesertTest {
	private static final Logger LOG = LoggerFactory.getLogger("vailor_wilds_test");

	private static void ground(GameTestHelper helper, Block block) {
		fill(helper, 0, 0, 0, 31, 0, 23, block);
	}

	private static void put(GameTestHelper helper, TestPlayer player, double x, double y, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		player.teleportTo(at.x, at.y, at.z);
	}

	private static boolean unhurt(TestPlayer player) {
		return player.getHealth() == player.getMaxHealth();
	}

	/** A hole one block wide and two long, from x 10 to 11. */
	private static void hole(GameTestHelper helper) {
		fill(helper, 9, 1, 10, 12, 2, 12, Blocks.SANDSTONE);
		fill(helper, 10, 1, 11, 11, 2, 11, Blocks.AIR);
	}

	// ---- Scorpion ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void scorpionStingsWhoeverTouchesIt(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		hole(helper);
		Scorpion scorpion = spawn(helper, DesertAnimals.SCORPION, 10.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, unhurt(player) && !scorpion.hasPose(Gestures.THREAT), "minds someone outside"))
				.thenExecute(() -> put(helper, player, 10.7, 1, 11.5))
				.thenWaitUntil(() -> check(helper, scorpion.hasPose(Gestures.THREAT), "no tail in the air"))
				.thenExecute(() -> check(helper, unhurt(player), "no warning"))
				.thenWaitUntil(() -> check(helper, !unhurt(player) && player.hasEffect(MobEffects.POISON), "no sting"))
				.thenExecuteFor(60, () -> check(helper, player.getHealth() > 12, "stung again at once"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void scorpionHidesBesideAStoneByDay(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		helper.setBlock(new BlockPos(14, 1, 11), Blocks.STONE);
		Scorpion scorpion = spawn(helper, DesertAnimals.SCORPION, 10.5, 1, 11.5);
		helper.succeedWhen(() -> {
			check(helper, scorpion.isResting(), "still about");
			// The stone or a wall of the field. It settles as soon as it is a step from the place beside it.
			BlockPos at = scorpion.blockPosition();
			check(helper, BlockPos.betweenClosedStream(at.offset(-2, 0, -2), at.offset(2, 0, 2))
					.anyMatch(pos -> !helper.getLevel().isEmptyBlock(pos)), "rests in the open at " + at);
		});
	}

	// ---- Rattlesnake ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void rattlesnakeForgivesWhoeverStandsStill(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Rattlesnake snake = fed(spawn(helper, DesertAnimals.RATTLESNAKE, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, snake.hasPose(Gestures.THREAT), "no rattle"))
				.thenExecuteFor(120, () -> check(helper, unhurt(player), "bit someone standing still"))
				.thenWaitUntil(() -> check(helper, !snake.hasPose(Gestures.THREAT) && snake.isCalm(), "never calmed down"))
				.thenExecuteFor(60, () -> check(helper, unhurt(player), "bit after making peace"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void rattlesnakeBitesWhoeverComesCloserAfterTheRattle(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Rattlesnake snake = fed(spawn(helper, DesertAnimals.RATTLESNAKE, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 14, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, snake.hasPose(Gestures.THREAT), "no rattle"))
				.thenExecute(() -> player.teleportTo(snake.getX() + 2, snake.getY(), snake.getZ()))
				.thenExecuteFor(38, () -> check(helper, unhurt(player), "bit within two seconds"))
				.thenIdle(8)
				.thenExecute(() -> player.teleportTo(snake.getX() + 1.2, snake.getY(), snake.getZ()))
				.thenWaitUntil(() -> check(helper, !unhurt(player) && player.hasEffect(MobEffects.POISON), "no bite"))
				.thenExecuteFor(60, () -> check(helper, player.getHealth() > 10, "bit again at once"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Roadrunner ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void roadrunnerEatsRattlesnakes(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Roadrunner bird = spawn(helper, DesertAnimals.ROADRUNNER, 8.5, 1, 11.5);
		Rattlesnake snake = spawn(helper, DesertAnimals.RATTLESNAKE, 14.5, 1, 11.5);
		helper.succeedWhen(() -> {
			check(helper, !bird.hasEffect(MobEffects.POISON), "poisoned");
			check(helper, !snake.isAlive(), "the snake lives");
			check(helper, bird.isAlive(), "the bird died");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void roadrunnerRacesRunnersAndLooksBack(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Roadrunner bird = fed(spawn(helper, DesertAnimals.ROADRUNNER, 5.5, 1, 14.5));
		TestPlayer player = TestPlayer.join(helper, 13.5, 1, 11.5);
		Vec3 ahead = helper.absoluteVec(new Vec3(22.5, 1, 11.5));
		player.lookAt(EntityAnchorArgument.Anchor.FEET, ahead);
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> player.setSprinting(true))
				.thenWaitUntil(() -> check(helper, bird.position().distanceTo(ahead) < 3, "does not run ahead"))
				.thenExecute(() -> player.setSprinting(false))
				.thenWaitUntil(() -> check(helper, bird.hasPose(Gestures.HIGH), "does not look back"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void roadrunnerIsWonOverInTwoDays(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Roadrunner bird = spawn(helper, DesertAnimals.ROADRUNNER, 10.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPIDER_EYE, 8));
		long morning = (helper.getLevel().getGameTime() / 24000 + 1) * 24000 + 1000;
		at(helper, morning, () -> {
			for (int i = 0; i < 3; i++) {
				bird.mobInteract(player, InteractionHand.MAIN_HAND);
			}
		});
		check(helper, player.getMainHandItem().getCount() == 6 && !bird.isTame(), "should take two meals a day");
		Roadrunner[] later = new Roadrunner[1];
		at(helper, morning + 24000, () -> {
			later[0] = saveAndLoad(helper, bird);
			later[0].mobInteract(player, InteractionHand.MAIN_HAND);
			check(helper, !later[0].isTame(), "won after three meals");
			later[0].mobInteract(player, InteractionHand.MAIN_HAND);
		});
		check(helper, later[0].isTame() && later[0].isOwnedBy(player), "not won after four meals on two days");
		player.leave();
		helper.succeed();
	}

	private static Roadrunner staysHome(GameTestHelper helper, TestPlayer owner) {
		Roadrunner bird = fed(spawn(helper, DesertAnimals.ROADRUNNER, 5.5, 1, 11.5));
		bird.tame(owner);
		bird.keeping().order(Order.STAY_HOME);
		BlockPos home = bird.blockPosition();
		helper.onEachTick(() -> check(helper, home.closerToCenterThan(bird.position(), Keeping.HOME_RANGE + 2), "left home"));
		return bird;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void roadrunnerToldToStayRacesOnlyAtHome(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 5.5);
		Roadrunner bird = staysHome(helper, player);
		Vec3 inside = helper.absoluteVec(new Vec3(11.5, 1, 14.5));
		player.lookAt(EntityAnchorArgument.Anchor.FEET, helper.absoluteVec(new Vec3(20.5, 1, 5.5)));
		helper.startSequence()
				.thenExecute(() -> player.setSprinting(true))
				.thenIdle(120)
				.thenExecute(() -> player.lookAt(EntityAnchorArgument.Anchor.FEET, inside))
				.thenWaitUntil(() -> check(helper, bird.position().distanceTo(inside) < 3, "does not race at home either"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void roadrunnerToldToStayHuntsOnlyAtHome(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		TestPlayer player = TestPlayer.join(helper, 3.5, 1, 11.5);
		Roadrunner bird = staysHome(helper, player);
		Rattlesnake snake = spawn(helper, DesertAnimals.RATTLESNAKE, 21.5, 1, 11.5);
		snake.setNoAi(true);
		Vec3 outside = snake.position();
		Vec3 inside = helper.absoluteVec(new Vec3(14.5, 1, 11.5));
		helper.startSequence()
				.thenExecuteFor(200, () -> check(helper, bird.getTarget() == null, "hunts far from home"))
				.thenExecute(() -> snake.teleportTo(inside.x, inside.y, inside.z))
				.thenWaitUntil(() -> check(helper, bird.getTarget() == snake, "does not hunt at home"))
				.thenExecute(() -> snake.teleportTo(outside.x, outside.y, outside.z))
				.thenIdle(5)
				.thenExecuteFor(60, () -> check(helper, bird.getTarget() == null, "still after a snake that got away"))
				.thenExecute(() -> snake.teleportTo(inside.x, inside.y, inside.z))
				.thenWaitUntil(() -> check(helper, !snake.isAlive(), "the snake lives"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	/** Does something at another time of the world, and puts the time back before anyone else notices. */
	private static void at(GameTestHelper helper, long time, Runnable what) {
		var clock = helper.getLevel().getServer().getWorldData().overworldData();
		long now = clock.getGameTime();
		clock.setGameTime(time);
		try {
			what.run();
		} finally {
			clock.setGameTime(now);
		}
	}

	// ---- Lizard ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aLostTailGrowsBackWhereverTheLizardWasStored(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Lizard lizard = fed(spawn(helper, DesertAnimals.LIZARD, 10.5, 1, 11.5));
		var blow = helper.getLevel().damageSources().mobAttack(spawn(helper, DesertAnimals.ROADRUNNER, 12.5, 1, 11.5));
		long lost = helper.getLevel().getGameTime();
		lizard.hurtServer(helper.getLevel(), blow, 1);
		int[][] ages = {{0, 0}, {6000, 2}, {11999, 3}, {12000, 4}, {500000, 4}};
		for (int[] age : ages) {
			at(helper, lost + age[0], () -> {
				Lizard loaded = saveAndLoad(helper, lizard);
				check(helper, loaded.tail() == age[1], "after " + age[0] + " ticks its tail is " + loaded.tail() + ", not " + age[1]);
				check(helper, saveAndLoad(helper, loaded).tail() == age[1], "a second saving changed its tail");
			});
		}
		helper.succeed();
	}


	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void lizardLeavesItsTailToWhoeverStrikesIt(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Lizard lizard = fed(spawn(helper, DesertAnimals.LIZARD, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 11.5);
		player.sneak(true);
		var blow = helper.getLevel().damageSources().playerAttack(player);
		helper.startSequence()
				.thenExecuteFor(40, () -> check(helper, lizard.getMoveControl().getSpeedModifier() <= 1.3, "runs from someone who sneaks"))
				.thenExecute(() -> {
					player.sneak(false);
					check(helper, !lizard.hurtServer(helper.getLevel(), blow, 20) && lizard.isAlive(), "the first blow killed it");
					check(helper, lizard.tail() == 0, "kept its tail");
					helper.assertItemEntityPresent(DesertFood.LIZARD_TAIL);
				})
				.thenWaitUntil(() -> check(helper, lizard.distanceTo(player) > 5, "does not run"))
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, saveAndLoad(helper, lizard).tail() == 0, "saving grew the tail back");
					check(helper, lizard.hurtServer(helper.getLevel(), blow, 20) && !lizard.isAlive(), "it had only one tail to give");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void lizardLiesInTheSun(GameTestHelper helper) {
		ground(helper, Blocks.SANDSTONE);
		Lizard lizard = fed(spawn(helper, DesertAnimals.LIZARD, 15.5, 1, 11.5));
		TestPlayer[] player = new TestPlayer[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, lizard.isResting(), "never basks"))
				.thenIdle(5)
				.thenExecute(() -> {
					player[0] = TestPlayer.join(helper, 15.5, 1, 11.5);
					player[0].teleportTo(lizard.getX() + 2, lizard.getY(), lizard.getZ());
				})
				.thenWaitUntil(() -> check(helper, !lizard.isResting() && lizard.distanceTo(player[0]) > 3.5, "lets people walk up to it"))
				.thenExecute(() -> player[0].leave())
				.thenSucceed();
	}

	// ---- Snail ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void snailClimbsOverAWallAtNight(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		fill(helper, 9, 1, 10, 13, 2, 14, Blocks.STONE);
		fill(helper, 11, 1, 12, 11, 2, 12, Blocks.AIR);
		Snail snail = spawn(helper, DesertAnimals.SNAIL, 11.5, 1, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, snail.isClimbing() && snail.getY() > helper.absolutePos(BlockPos.ZERO).getY() + 1.8,
						"does not climb"))
				.thenWaitUntil(() -> check(helper, !snail.isClimbing() && snail.onGround()
						&& snail.getY() > helper.absolutePos(BlockPos.ZERO).getY() + 2.9, "does not reach the top"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void snailStaysInItsShellOnADryDay(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		Snail snail = spawn(helper, DesertAnimals.SNAIL, 11.5, 1, 12.5);
		Vec3[] at = new Vec3[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, snail.isResting(), "still out"))
				.thenExecute(() -> at[0] = snail.position())
				.thenExecuteFor(150, () -> check(helper, snail.position().distanceTo(at[0]) < 0.05, "walks about in the sun"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = "vailor_wilds_test:rainy_day", maxTicks = 1200, skyAccess = true)
	public void rainBringsASnailOutByDay(GameTestHelper helper) {
		// Deserts, where the tests stand, have no rain.
		FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(31, 7, 23)),
				helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
		ground(helper, Blocks.GRASS_BLOCK);
		fill(helper, 20, 3, 8, 28, 3, 16, Blocks.STONE);
		Snail wet = spawn(helper, DesertAnimals.SNAIL, 8.5, 1, 12.5);
		Snail dry = spawn(helper, DesertAnimals.SNAIL, 24.5, 1, 12.5);
		Vec3[] at = new Vec3[1];
		double[] crept = {0};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getLevel().isRainingAt(wet.blockPosition()), "no rain"))
				.thenIdle(45)
				.thenExecute(() -> at[0] = wet.position())
				.thenExecuteFor(150, () -> {
					check(helper, !wet.isResting() && dry.isResting(), "wet one resting " + wet.isResting() + ", dry one resting " + dry.isResting());
					// The way it went, for it may turn round and end where it began.
					crept[0] += wet.position().distanceTo(at[0]);
					at[0] = wet.position();
				})
				.thenExecute(() -> check(helper, crept[0] > 0.8, "sits still in the rain, crept " + crept[0]))
				.thenSucceed();
	}

	// ---- Beetle ----

	/** All within one tick of the world, so whatever grows was helped and did not grow by itself. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, skyAccess = true)
	public void ladybirdsHelpCropsAndOtherBeetlesDoNot(GameTestHelper helper) {
		check(helper, grownBy(helper, Beetle.STAG) == 0, "a stag beetle helped");
		int grown = grownBy(helper, Beetle.LADYBIRD);
		check(helper, grown > 3 && grown < 80, "ladybirds helped " + grown + " times, about 25 expected");
		helper.succeed();
	}

	/** Twenty beetles on a field of wheat for 1500 ticks each. */
	private static int grownBy(GameTestHelper helper, int look) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.FARMLAND);
		fill(helper, 0, 1, 0, 31, 1, 23, Blocks.WHEAT);
		for (int i = 0; i < 20; i++) {
			Beetle beetle = spawn(helper, DesertAnimals.BEETLE, 8.5 + i % 5 * 3, 1, 6.5 + i / 5 * 3);
			beetle.setVariant(look);
			for (int tick = 0; tick < 1500; tick++) {
				beetle.tickCount++;
				beetle.tick();
			}
			beetle.discard();
		}
		int grown = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 31, 1, 23)) {
			var plant = helper.getBlockState(pos);
			grown += plant.is(Blocks.WHEAT) ? plant.getValue(CropBlock.AGE) : 0;
		}
		return grown;
	}


	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 3000)
	public void beetleFliesToALampAndLandsOnItsBack(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		helper.setBlock(new BlockPos(20, 2, 12), Blocks.GLOWSTONE);
		BlockPos lamp = helper.absolutePos(new BlockPos(20, 2, 12));
		Beetle beetle = spawn(helper, DesertAnimals.BEETLE, 10.5, 1, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, beetle.isFlying(), "takes no notice of the lamp"))
				.thenWaitUntil(() -> check(helper, beetle.isOnItsBack(), "never lands on its back"))
				.thenExecute(() -> check(helper, beetle.distanceToSqr(Vec3.atCenterOf(lamp)) < 64, "landed far from the lamp"))
				.thenWaitUntil(() -> check(helper, !beetle.isOnItsBack(), "never gets up"))
				.thenSucceed();
	}

	// ---- All ----

	/** Forty at once, against forty chickens. Prints the figures. The limit is generous, as other work may slow a run. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT)
	public void fortySmallAnimalsCostNoMoreThanChickens(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		fill(helper, 20, 1, 12, 20, 1, 12, Blocks.GLOWSTONE);
		double chickens = cost(helper, EntityTypes.CHICKEN);
		for (EntityType<? extends Mob> type : List.of(DesertAnimals.SCORPION, DesertAnimals.RATTLESNAKE, DesertAnimals.LIZARD,
				DesertAnimals.SNAIL, DesertAnimals.BEETLE)) {
			double cost = cost(helper, type);
			LOG.info("COST 40 {}: {} microseconds a tick, 40 chickens: {}", EntityType.getKey(type).getPath(), Math.round(cost),
					Math.round(chickens));
			check(helper, cost < 3 * chickens + 200, "40 cost " + cost + " microseconds a tick, chickens " + chickens);
		}
		helper.succeed();
	}

	private static double cost(GameTestHelper helper, EntityType<? extends Mob> type) {
		List<Mob> crowd = new ArrayList<>();
		for (int i = 0; i < 40; i++) {
			crowd.add(helper.spawn(type, new Vec3(6.5 + i % 8 * 2, 1, 6.5 + i / 8 * 2)));
		}
		long from = 0;
		for (int tick = 0; tick < 700; tick++) {
			if (tick == 300) {
				from = System.nanoTime();
			}
			for (Mob mob : crowd) {
				mob.tickCount++;
				mob.tick();
			}
		}
		double micros = (System.nanoTime() - from) / 1000.0 / 400;
		crowd.forEach(Mob::discard);
		return micros;
	}


	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, skyAccess = true)
	public void scorpionsAndSnakesCanAppearOnSandInTheDark(GameTestHelper helper) {
		ground(helper, Blocks.SAND);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getLevel().isDarkOutside(), "not night"))
				.thenExecute(() -> {
					for (var type : List.of(DesertAnimals.SCORPION, DesertAnimals.RATTLESNAKE)) {
						Mob animal = helper.spawn(type, new Vec3(10.5, 1, 11.5));
						check(helper, animal.checkSpawnRules(helper.getLevel(), EntitySpawnReason.NATURAL), "no " + type + " by night");
						animal.discard();
					}
				})
				.thenSucceed();
	}

	@GameTest
	public void smallLifeTakesNoRoomFromLargerAnimals(GameTestHelper helper) {
		check(helper, spawnsIn(helper, DesertAnimals.SCORPION, MobCategory.AMBIENT, Biomes.DESERT), "no scorpions in deserts");
		check(helper, spawnsIn(helper, DesertAnimals.RATTLESNAKE, MobCategory.AMBIENT, Biomes.BADLANDS), "no rattlesnakes in badlands");
		check(helper, spawnsIn(helper, DesertAnimals.ROADRUNNER, MobCategory.CREATURE, Biomes.DESERT), "no roadrunners in deserts");
		check(helper, spawnsIn(helper, DesertAnimals.SNAIL, MobCategory.AMBIENT, Biomes.SWAMP), "no snails in swamps");
		check(helper, spawnsIn(helper, DesertAnimals.BEETLE, MobCategory.AMBIENT, Biomes.FOREST), "no beetles in forests");
		check(helper, spawnsIn(helper, DesertAnimals.LIZARD, MobCategory.AMBIENT, Biomes.SAVANNA), "no lizards in savannas");
		check(helper, !spawnsIn(helper, DesertAnimals.SCORPION, MobCategory.AMBIENT, Biomes.PLAINS), "scorpions in plains");
		helper.succeed();
	}
}
