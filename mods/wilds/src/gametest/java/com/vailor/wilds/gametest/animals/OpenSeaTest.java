package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.dappled.DappledAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.opensea.Jellyfish;
import com.vailor.wilds.infrastructure.opensea.MantaRay;
import com.vailor.wilds.infrastructure.opensea.Octopus;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimals;
import com.vailor.wilds.infrastructure.opensea.WhaleShark;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The manta ray, whale shark, jellyfish and octopus. */
public final class OpenSeaTest {
	private static final Logger LOG = LoggerFactory.getLogger("OpenSea");
	private static final String PEACEFUL = "vailor_wilds_test:peaceful";

	private static void breathe(TestPlayer player) {
		player.setAirSupply(player.getMaxAirSupply());
	}

	private static double height(GameTestHelper helper, LivingEntity animal) {
		return helper.relativeVec(animal.position()).y;
	}

	/** Swims on without running into things, for as long as the test lasts. */
	private static void cruises(GameTestHelper helper, OpenSeaAnimal fish, double slowest, double fastest) {
		Vec3[] last = {fish.position()};
		double[] swum = {0};
		int[] stuck = {0};
		helper.onEachTick(() -> {
			swum[0] += fish.position().subtract(last[0]).horizontalDistance();
			last[0] = fish.position();
			stuck[0] += fish.horizontalCollision ? 1 : 0;
		});
		helper.startSequence()
				.thenIdle(600)
				.thenExecute(() -> {
					double speed = swum[0] / 600;
					check(helper, speed > slowest && speed < fastest, "swims " + speed + " a tick, blocked for " + stuck[0]);
					check(helper, stuck[0] < 60, "pressed against the wall for " + stuck[0] + " ticks");
					check(helper, fish.isInWater() && fish.getHealth() == fish.getMaxHealth(), "in trouble");
				})
				.thenSucceed();
	}

	// ---- Manta ray ----

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aMantaGlidesOnAndOn(GameTestHelper helper) {
		sea(helper);
		cruises(helper, spawn(helper, OpenSeaAnimals.MANTA_RAY, 15.5, 3, 11.5), 0.04, 0.2);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500, skyAccess = true)
	public void aMantaLeapsClearOfTheWater(GameTestHelper helper) {
		sea(helper);
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 6.5, 3, 11.5);
		manta.setYRot(-90);
		manta.leap();
		double[] highest = {0};
		helper.onEachTick(() -> highest[0] = Math.max(highest[0], height(helper, manta)));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, highest[0] > 7.3, "only got to " + highest[0]))
				.thenWaitUntil(() -> check(helper, height(helper, manta) < 5.5 && manta.act() == Act.NONE, "hangs in the air"))
				.thenExecute(() -> check(helper, highest[0] < 11 && manta.getHealth() == manta.getMaxHealth(), "leapt to " + highest[0] + " or hurt itself"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aMantaTurnsASomersault(GameTestHelper helper) {
		sea(helper);
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 15.5, 5.2, 11.5);
		manta.loop();
		double[] range = {99, -99};
		boolean[] turning = {false};
		helper.onEachTick(() -> {
			boolean loops = manta.act() == Act.LOOPING_UP || manta.act() == Act.LOOPING_DOWN;
			turning[0] |= loops;
			if (loops) {
				range[0] = Math.min(range[0], height(helper, manta));
				range[1] = Math.max(range[1], height(helper, manta));
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, turning[0] && manta.act() == Act.NONE, "never turned over"))
				.thenExecute(() -> check(helper, range[1] - range[0] > 1.5 && manta.isInWater(), "a flat loop: " + (range[1] - range[0])))
				.thenSucceed();
	}

	/** Swims up and down the field while the animal is with them, or stays where they are. */
	private static void keepsCompany(GameTestHelper helper, boolean swims) {
		sea(helper);
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 12.5, 3, 7.5);
		TestPlayer player = TestPlayer.join(helper, 16.5, 3, 11.5);
		int[] at = {0};
		helper.onEachTick(() -> {
			breathe(player);
			double x = swims ? 15.5 + 8 * Math.sin(at[0]++ * 0.012) : 16.5;
			Vec3 spot = helper.absoluteVec(new Vec3(x, 3, 11.5));
			player.teleportTo(spot.x, spot.y, spot.z);
		});
		double[] far = {0};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, manta.isWith(player), "takes no interest"))
				.thenIdle(80)
				.thenExecuteFor(150, () -> {
					far[0] += manta.distanceTo(player) / 150;
					check(helper, manta.isWith(player), "left at once");
				})
				.thenExecute(() -> check(helper, far[0] < 7.5 && far[0] > 1.5, "keeps " + far[0] + " away"))
				.thenWaitUntil(() -> check(helper, !manta.isWith(player), "never leaves"))
				.thenExecuteFor(200, () -> check(helper, !manta.isWith(player), "came straight back"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth() && manta.getTarget() == null, "hurt them");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 2000)
	public void aMantaGoesAlongWithASwimmer(GameTestHelper helper) {
		keepsCompany(helper, true);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 2000)
	public void aMantaCirclesSomebodyWhoWaits(GameTestHelper helper) {
		keepsCompany(helper, false);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aLoopDoesNotEndTheCompany(GameTestHelper helper) {
		sea(helper);
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 12.5, 3, 7.5);
		TestPlayer player = TestPlayer.join(helper, 16.5, 3, 11.5);
		Vec3 spot = player.position();
		helper.onEachTick(() -> {
			breathe(player);
			player.teleportTo(spot.x, spot.y, spot.z);
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, manta.isWith(player), "takes no interest"))
				.thenIdle(20)
				.thenExecute(manta::loop)
				.thenWaitUntil(() -> check(helper, manta.act() == Act.LOOPING_UP || manta.act() == Act.LOOPING_DOWN, "turns no loop"))
				.thenWaitUntil(() -> check(helper, manta.act() == Act.NONE, "never stops looping"))
				.thenExecuteFor(60, () -> check(helper, manta.isWith(player), "forgot its friend"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 800)
	public void aHurtMantaDivesAndNeverAnswers(GameTestHelper helper) {
		sea(helper);
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 8.5, 5.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 6.5, 4, 11.5);
		helper.onEachTick(() -> breathe(player));
		double[] farthest = {0};
		double[] lowest = {9};
		helper.startSequence()
				.thenExecute(() -> manta.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2))
				.thenExecuteFor(150, () -> {
					farthest[0] = Math.max(farthest[0], manta.distanceTo(player));
					lowest[0] = Math.min(lowest[0], height(helper, manta));
				})
				.thenExecute(() -> check(helper, farthest[0] > 10 && lowest[0] < 3.2, "got " + farthest[0] + " away and down to " + lowest[0]))
				.thenExecuteFor(300, () -> check(helper, !manta.isWith(player) && manta.getTarget() == null, "came back"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt them");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void aboutOneMantaInFourIsBlack(GameTestHelper helper) {
		sea(helper);
		int black = 0;
		MantaRay manta = spawn(helper, OpenSeaAnimals.MANTA_RAY, 15.5, 3, 11.5);
		for (int i = 0; i < 400; i++) {
			manta.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(manta.blockPosition()), EntitySpawnReason.NATURAL, null);
			black += manta.variant() == MantaRay.BLACK ? 1 : 0;
		}
		check(helper, black > 55 && black < 150, black + " of 400 are black");
		helper.succeed();
	}

	// ---- Whale shark ----

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aWhaleSharkCruisesSlowly(GameTestHelper helper) {
		sea(helper);
		cruises(helper, spawn(helper, OpenSeaAnimals.WHALE_SHARK, 15.5, 2.5, 11.5), 0.02, 0.1);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aWhaleSharkFeedsAndHarmsNobody(GameTestHelper helper) {
		sea(helper);
		WhaleShark giant = spawn(helper, OpenSeaAnimals.WHALE_SHARK, 15.5, 2.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 17.5, 2, 11.5);
		TropicalFish fish = helper.spawn(EntityTypes.TROPICAL_FISH, new BlockPos(12, 3, 8));
		fish.setPersistenceRequired();
		helper.onEachTick(() -> breathe(player));
		helper.startSequence()
				.thenExecute(giant::feed)
				.thenWaitUntil(() -> check(helper, giant.act() == Act.FEEDING, "keeps its mouth shut"))
				.thenWaitUntil(() -> check(helper, giant.act() == Act.NONE, "never shuts it again"))
				.thenExecute(() -> giant.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2))
				.thenExecuteFor(200, () -> check(helper, giant.getTarget() == null, "answers a blow"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth() && fish.isAlive() && fish.getHealth() == fish.getMaxHealth(), "harmed somebody");
					player.leave();
				})
				.thenSucceed();
	}

	private static boolean hasForeignGoal(Mob fish) {
		return fish.getGoalSelector().getAvailableGoals().stream().anyMatch(goal -> goal.getGoal().getClass().getName().contains("opensea"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200)
	public void smallFishJoinTheGiantAndAreLetGo(GameTestHelper helper) {
		sea(helper);
		WhaleShark giant = spawn(helper, OpenSeaAnimals.WHALE_SHARK, 15.5, 2.5, 11.5);
		List<Mob> fish = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			BlockPos at = new BlockPos(5 + 3 * i, 3, i % 2 == 0 ? 4 : 18);
			Mob one = i % 2 == 0 ? helper.spawn(EntityTypes.TROPICAL_FISH, at) : helper.spawn(EntityTypes.SALMON, at);
			one.setPersistenceRequired();
			fish.add(one);
		}
		Mob stranger = helper.spawn(EntityTypes.PUFFERFISH, new BlockPos(15, 3, 6));
		double[] apart = {0};
		// Others may join at any time, from far away; these have had time to catch up.
		List<Mob> first = new ArrayList<>();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, giant.companions() >= 2, "swims alone"))
				.thenExecute(() -> fish.stream().filter(OpenSeaTest::hasForeignGoal).forEach(first::add))
				.thenIdle(200)
				.thenExecuteFor(200, () -> {
					List<Mob> with = fish.stream().filter(OpenSeaTest::hasForeignGoal).toList();
					check(helper, !with.isEmpty() && with.size() <= 6, with.size() + " fish");
					apart[0] += first.stream().filter(with::contains).mapToDouble(giant::distanceTo).average().orElse(99) / 200;
				})
				.thenExecute(() -> {
					LOG.info("Small fish keep {} from the whale shark", apart[0]);
					check(helper, apart[0] < 5, "they stay " + apart[0] + " away");
					check(helper, !hasForeignGoal(stranger), "took a pufferfish");
					giant.discard();
				})
				.thenIdle(2)
				.thenExecute(() -> check(helper, fish.stream().noneMatch(OpenSeaTest::hasForeignGoal), "still under its spell"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void aSecondWhaleSharkIsTheYoungOfTheFirst(GameTestHelper helper) {
		sea(helper);
		SpawnGroupData group = null;
		for (int i = 0; i < 2; i++) {
			WhaleShark giant = spawn(helper, OpenSeaAnimals.WHALE_SHARK, 8.5 + 12 * i, 2.5, 11.5);
			group = giant.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(giant.blockPosition()), EntitySpawnReason.NATURAL, group);
			check(helper, giant.isBaby() == (i == 1), "number " + i + " has the wrong age");
		}
		helper.succeed();
	}

	// ---- Jellyfish ----

	private static Jellyfish jelly(GameTestHelper helper, double x, double y, double z) {
		return spawn(helper, OpenSeaAnimals.JELLYFISH, x, y, z);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1300)
	public void aSwarmDriftsAndStaysTogether(GameTestHelper helper) {
		sea(helper);
		List<Jellyfish> swarm = List.of(jelly(helper, 14.5, 3, 10.5), jelly(helper, 16.5, 4, 11.5), jelly(helper, 15.5, 2, 13.5), jelly(helper, 17.5, 3, 9.5));
		Vec3 start = swarm.getFirst().position();
		double[] range = {99, -99};
		double[] swum = {0};
		helper.onEachTick(() -> {
			range[0] = Math.min(range[0], height(helper, swarm.getFirst()));
			range[1] = Math.max(range[1], height(helper, swarm.getFirst()));
			swum[0] += swarm.getFirst().getDeltaMovement().horizontalDistance();
		});
		helper.startSequence()
				.thenIdle(5)
				.thenExecuteFor(1200, () -> swarm.forEach(one -> check(helper, one.isInWater(), "left the water at " + height(helper, one))))
				.thenExecute(() -> {
					double drifted = swarm.getFirst().position().subtract(start).horizontalDistance();
					check(helper, drifted > 1 && swum[0] < 0.03 * 1200, "drifted " + drifted + ", swam " + swum[0]);
					check(helper, range[1] - range[0] > 0.3, "does not beat: " + range[0] + " to " + range[1]);
					swarm.forEach(one -> check(helper, one.distanceTo(swarm.getFirst()) < 12, "scattered: " + one.distanceTo(swarm.getFirst())));
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachSeaHasJellyfishOfOneColour(GameTestHelper helper) {
		sea(helper);
		swarmIn(helper, Biomes.OCEAN, Jellyfish.PINK);
		swarmIn(helper, Biomes.COLD_OCEAN, Jellyfish.BLUE);
		swarmIn(helper, Biomes.WARM_OCEAN, Jellyfish.ORANGE);
		helper.succeed();
	}

	private static void swarmIn(GameTestHelper helper, ResourceKey<Biome> key, int look) {
		var biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
		check(helper, FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(31, 7, 23)), biome)
				.left().isPresent(), "the biome did not change");
		SpawnGroupData group = null;
		for (int i = 0; i < 4; i++) {
			Jellyfish one = jelly(helper, 10.5 + 3 * i, 3, 11.5);
			group = one.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(one.blockPosition()), EntitySpawnReason.NATURAL, group);
			check(helper, one.variant() == look, "look " + one.variant() + " in " + key.identifier().getPath());
			one.discard();
		}
	}

	/** Keeps them together, so that they touch all the time. */
	private static void hold(GameTestHelper helper, LivingEntity other, Jellyfish jelly) {
		Vec3 at = helper.absoluteVec(new Vec3(15.5, 2, 11.5));
		jelly.snapTo(at);
		other.teleportTo(at.x + 0.4, at.y, at.z);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 300)
	public void touchingAJellyfishStingsALittle(GameTestHelper helper) {
		sea(helper);
		Jellyfish jelly = jelly(helper, 15.5, 2, 11.5);
		TestPlayer player = TestPlayer.join(helper, 25.5, 1, 11.5);
		player.setMode(GameType.CREATIVE);
		boolean[] apart = {false};
		int[] stung = {0};
		helper.onEachTick(() -> {
			breathe(player);
			if (!apart[0]) {
				hold(helper, player, jelly);
			}
		});
		helper.startSequence()
				.thenExecuteFor(70, () -> check(helper, !player.hasEffect(MobEffects.POISON) && player.getHealth() == player.getMaxHealth(), "stung a creative player"))
				.thenExecute(() -> player.setMode(GameType.SURVIVAL))
				.thenWaitUntil(() -> check(helper, player.hasEffect(MobEffects.POISON), "no sting"))
				.thenExecute(() -> {
					check(helper, player.getEffect(MobEffects.POISON).getDuration() <= 60, "poisoned for too long");
					check(helper, player.getMaxHealth() - player.getHealth() <= 2, "hurts a lot: " + player.getHealth());
				})
				.thenExecuteFor(50, () -> stung[0] = Math.max(stung[0], (int) Math.ceil(player.getMaxHealth() - player.getHealth())))
				.thenExecute(() -> {
					check(helper, stung[0] <= 4, "stung again and again: " + stung[0]);
					apart[0] = true;
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 300)
	public void jellyfishSpareEachOtherAndTheSea(GameTestHelper helper) {
		sea(helper);
		Jellyfish jelly = jelly(helper, 15.5, 2, 11.5);
		List<LivingEntity> spared = List.of(jelly(helper, 15.5, 2, 11.5), helper.spawn(EntityTypes.TURTLE, new BlockPos(15, 2, 11)),
				helper.spawn(EntityTypes.COD, new BlockPos(15, 2, 11)), spawn(helper, OpenSeaAnimals.OCTOPUS, 15.5, 2, 11.5));
		helper.onEachTick(() -> spared.forEach(other -> hold(helper, other, jelly)));
		helper.startSequence()
				.thenExecuteFor(150, () -> spared.forEach(other -> check(helper, !other.hasEffect(MobEffects.POISON) && other.getHealth() == other.getMaxHealth(),
						"stung " + other.getName().getString())))

				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = PEACEFUL, maxTicks = 200)
	public void onPeacefulNobodyIsStung(GameTestHelper helper) {
		sea(helper);
		Jellyfish jelly = jelly(helper, 15.5, 2, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 2, 11.5);
		helper.onEachTick(() -> {
			breathe(player);
			hold(helper, player, jelly);
		});
		helper.startSequence()
				.thenExecuteFor(120, () -> check(helper, !player.hasEffect(MobEffects.POISON) && player.getHealth() == player.getMaxHealth(), "stung on peaceful"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 500)
	public void aStrandedJellyfishLiesStillAndDriesOut(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		Jellyfish jelly = jelly(helper, 15.5, 1, 11.5);
		jelly.setAirSupply(60);
		Vec3 start = jelly.position();
		helper.startSequence()
				.thenExecuteFor(50, () -> check(helper, jelly.position().distanceTo(start) < 0.2 && jelly.getHealth() == jelly.getMaxHealth(), "moves about or dries at once"))
				.thenWaitUntil(() -> check(helper, !jelly.isAlive(), "does not dry out"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 3000)
	public void aTurtleEatsOneJellyfishAndLeavesTheOthers(GameTestHelper helper) {
		sea(helper);
		// A small pool: turtles travel, and in a wide one it may be far away from the swarm all the time.
		fill(helper, 9, 1, 5, 21, 7, 5, Blocks.GLASS);
		fill(helper, 9, 1, 17, 21, 7, 17, Blocks.GLASS);
		fill(helper, 9, 1, 6, 9, 7, 16, Blocks.GLASS);
		fill(helper, 21, 1, 6, 21, 7, 16, Blocks.GLASS);
		Turtle turtle = helper.spawn(EntityTypes.TURTLE, new BlockPos(12, 3, 11));
		turtle.setPersistenceRequired();
		// Without one it would set out for the middle of the world.
		turtle.setHomePos(turtle.blockPosition());
		Jellyfish named = jelly(helper, 13.5, 3, 11.5);
		named.setCustomName(Component.literal("Wobbles"));
		List<Jellyfish> swarm = List.of(jelly(helper, 16.5, 3, 9.5), jelly(helper, 17.5, 3, 11.5), jelly(helper, 16.5, 3, 13.5), jelly(helper, 18.5, 3, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, swarm.stream().filter(LivingEntity::isAlive).count() == 3, "has no appetite, "
						+ swarm.stream().mapToDouble(turtle::distanceTo).min().orElse(-1) + " from the nearest, at " + helper.relativeVec(turtle.position())))
				.thenExecuteFor(600, () -> check(helper, named.isAlive() && swarm.stream().filter(LivingEntity::isAlive).count() == 3, "ate more than one"))
				.thenExecute(() -> check(helper, turtle.getHealth() == turtle.getMaxHealth() && !turtle.hasEffect(MobEffects.POISON), "the turtle was stung"))
				.thenSucceed();
	}

	// ---- Octopus ----

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1300)
	public void anOctopusWalksOnTheBottom(GameTestHelper helper) {
		sea(helper);
		Octopus octopus = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 15.5, 1, 11.5));
		// As if somebody were in sight: nothing strolls about for long while no player is near.
		helper.onEachTick(() -> octopus.setNoActionTime(0));
		double[] walked = {0};
		double[] fastest = {0};
		double[] highest = {0};
		int[] moving = {0};
		Vec3[] was = {octopus.position()};
		helper.startSequence()
				.thenExecuteFor(1200, () -> {
					double step = octopus.position().subtract(was[0]).horizontalDistance();
					was[0] = octopus.position();
					walked[0] += step;
					moving[0] += step > 0.01 ? 1 : 0;
					fastest[0] = Math.max(fastest[0], step);
					highest[0] = Math.max(highest[0], height(helper, octopus));
				})
				.thenExecute(() -> {
					LOG.info("An octopus walked {} blocks in {} of 1200 ticks, at most {} a tick, at most at height {}", walked[0], moving[0], fastest[0], highest[0]);
					check(helper, walked[0] > 8, "walked only " + walked[0]);
					check(helper, highest[0] < 2.2, "rose to " + highest[0]);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void anOctopusTakesTheColourOfTheGround(GameTestHelper helper) {
		sea(helper);
		fill(helper, 16, 0, 0, 31, 0, 23, Blocks.FIRE_CORAL_BLOCK);
		Octopus onSand = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 6.5, 1, 11.5));
		Octopus onCoral = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 25.5, 1, 11.5));
		onSand.setVariant(Octopus.RED);
		onCoral.setVariant(Octopus.SAND);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 1.5);
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 2000, 0, false, false));
		player.setInvisible(true);
		boolean[] beside = {false};
		helper.onEachTick(() -> {
			breathe(player);
			Octopus near = beside[0] ? onCoral : onSand;
			player.teleportTo(near.getX(), near.getY(), near.getZ() + (helper.relativeVec(near.position()).z > 11 ? -5 : 5));
		});
		Vec3[] still = {Vec3.ZERO};
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, onSand.act() == Act.NONE, "hides from somebody it cannot see"))
				.thenExecute(() -> {
					player.removeEffect(MobEffects.INVISIBILITY);
					player.setInvisible(false);
				})
				.thenWaitUntil(() -> check(helper, onSand.act() == Act.HIDING, "does not hide"))
				.thenIdle(10)
				.thenExecute(() -> {
					check(helper, onSand.variant() == Octopus.SAND, "look " + onSand.variant() + " on sand");
					still[0] = onSand.position();
				})
				.thenExecuteFor(60, () -> check(helper, onSand.act() == Act.HIDING && onSand.position().distanceTo(still[0]) < 0.1, "fidgets"))
				.thenExecute(() -> beside[0] = true)
				.thenWaitUntil(() -> check(helper, onCoral.act() == Act.HIDING && onSand.act() == Act.NONE, "one does not hide or the other still does"))
				.thenExecute(() -> {
					check(helper, onCoral.variant() == Octopus.RED, "look " + onCoral.variant() + " on red coral");
					player.leave();
				})
				.thenSucceed();
	}

	/** It must shoot off, at least so many blocks, and be itself again afterwards. */
	private static void shootsOff(GameTestHelper helper, boolean struck) {
		sea(helper);
		Octopus octopus = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 11.5);
		helper.onEachTick(() -> breathe(player));
		Vec3[] from = {Vec3.ZERO};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, octopus.act() == Act.HIDING, "does not hide"))
				.thenExecute(() -> {
					from[0] = octopus.position();
					if (struck) {
						octopus.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
					} else {
						player.teleportTo(octopus.getX() - 1.2, octopus.getY(), octopus.getZ());
					}
				})
				.thenWaitUntil(() -> check(helper, octopus.act() == Act.JETTING, "stays"))
				.thenWaitUntil(() -> check(helper, octopus.act() != Act.JETTING, "never slows down"))
				.thenExecute(() -> {
					double went = octopus.position().distanceTo(from[0]);
					check(helper, went > 4 && octopus.distanceTo(player) > 4, "went only " + went);
					check(helper, player.getActiveEffects().isEmpty() && player.getHealth() == player.getMaxHealth(), "did something to the player");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void aStartledOctopusShootsOff(GameTestHelper helper) {
		shootsOff(helper, false);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void aStruckOctopusShootsOff(GameTestHelper helper) {
		shootsOff(helper, true);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200)
	public void rawFishBringsOctopusesTogether(GameTestHelper helper) {
		sea(helper);
		Octopus one = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 13.5, 1, 11.5));
		Octopus other = fed(spawn(helper, OpenSeaAnimals.OCTOPUS, 16.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 9.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 8));
		helper.onEachTick(() -> breathe(player));
		helper.startSequence()
				.thenExecuteFor(40, () -> check(helper, one.act() == Act.NONE && other.act() == Act.NONE, "afraid of somebody with food"))
				.thenExecute(() -> {
					player.interactOn(one, InteractionHand.MAIN_HAND, one.position());
					player.interactOn(other, InteractionHand.MAIN_HAND, other.position());
					check(helper, one.isInLove() && other.isInLove(), "not in love");
					player.leave();
				})
				.thenWaitUntil(() -> check(helper, helper.getEntities(OpenSeaAnimals.OCTOPUS).stream()
						.anyMatch(young -> young.isBaby() && young.isPersistenceRequired()), "no young, or one that will vanish"))
				.thenExecute(() -> check(helper, one.isPersistenceRequired(), "a fed one may vanish"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 2400)
	public void anOctopusEatsSmallThingsButNobodysPet(GameTestHelper helper) {
		sea(helper);
		Octopus octopus = spawn(helper, OpenSeaAnimals.OCTOPUS, 15.5, 1, 11.5);
		List<WildAnimal> crayfish = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			crayfish.add(spawn(helper, DappledAnimals.CRAYFISH, 12.5 + 2 * i, 1, i % 2 == 0 ? 8.5 : 14.5));
		}
		crayfish.getFirst().setCustomName(Component.literal("Pinchy"));
		helper.onEachTick(() -> octopus.setAppetite(new Appetite(0)));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, crayfish.stream().filter(LivingEntity::isAlive).count() <= 3, "caught nothing"))
				.thenExecuteFor(400, () -> check(helper, crayfish.getFirst().isAlive() && crayfish.stream().filter(LivingEntity::isAlive).count() >= 2,
						"ate a pet or the last ones"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 100)
	public void anOctopusDropsAtMostOneInkSac(GameTestHelper helper) {
		sea(helper);
		for (int i = 0; i < 24; i++) {
			spawn(helper, OpenSeaAnimals.OCTOPUS, 4.5 + i, 1, 11.5).hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 100);
		}
		for (OpenSeaAnimal other : List.of(spawn(helper, OpenSeaAnimals.MANTA_RAY, 8.5, 3, 4.5), spawn(helper, OpenSeaAnimals.WHALE_SHARK, 22.5, 3, 4.5),
				jelly(helper, 15.5, 3, 18.5))) {
			other.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
		}
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(31, 7, 23));
					int sacs = drops.stream().filter(drop -> drop.getItem().is(Items.INK_SAC)).mapToInt(drop -> drop.getItem().getCount()).sum();
					check(helper, sacs >= 3 && sacs <= 21, sacs + " ink sacs from 24");
					check(helper, drops.stream().allMatch(drop -> drop.getItem().is(Items.INK_SAC)), "something else was dropped");
				})
				.thenSucceed();
	}

	// ---- All of them ----

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachHasItsOwnSeas(GameTestHelper helper) {
		MobCategory large = MobCategory.WATER_CREATURE;
		MobCategory small = MobCategory.WATER_AMBIENT;
		for (ResourceKey<Biome> sea : List.of(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN)) {
			check(helper, spawnsIn(helper, OpenSeaAnimals.MANTA_RAY, large, sea) && spawnsIn(helper, OpenSeaAnimals.WHALE_SHARK, large, sea),
					"missing from " + sea.identifier().getPath());
		}
		for (ResourceKey<Biome> sea : List.of(Biomes.WARM_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN)) {
			check(helper, spawnsIn(helper, OpenSeaAnimals.JELLYFISH, small, sea), "no jellyfish in " + sea.identifier().getPath());
		}
		check(helper, spawnsIn(helper, OpenSeaAnimals.OCTOPUS, small, Biomes.WARM_OCEAN) && spawnsIn(helper, OpenSeaAnimals.OCTOPUS, small, Biomes.OCEAN), "no octopus");
		check(helper, !spawnsIn(helper, OpenSeaAnimals.MANTA_RAY, large, Biomes.COLD_OCEAN) && !spawnsIn(helper, OpenSeaAnimals.WHALE_SHARK, large, Biomes.OCEAN)
				&& !spawnsIn(helper, OpenSeaAnimals.OCTOPUS, small, Biomes.COLD_OCEAN) && !spawnsIn(helper, OpenSeaAnimals.JELLYFISH, small, Biomes.RIVER), "in the wrong water");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void savingKeepsTheirLooks(GameTestHelper helper) {
		sea(helper);
		List<OpenSeaAnimal> all = List.of(spawn(helper, OpenSeaAnimals.MANTA_RAY, 5.5, 3, 5.5), spawn(helper, OpenSeaAnimals.WHALE_SHARK, 15.5, 3, 5.5),
				jelly(helper, 25.5, 3, 5.5), spawn(helper, OpenSeaAnimals.OCTOPUS, 25.5, 1, 15.5));
		for (OpenSeaAnimal animal : all) {
			animal.setVariant(1);
			animal.setAge(-5000);
			animal.setHealth(3);
			OpenSeaAnimal loaded = saveAndLoad(helper, animal);
			check(helper, loaded.variant() == 1 && loaded.isBaby() && loaded.getHealth() == 3 && loaded.act() == Act.NONE,
					animal.getName().getString() + " came back changed");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void outOfTheWaterTheBigOnesDryOut(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		List<OpenSeaAnimal> stranded = List.of(spawn(helper, OpenSeaAnimals.MANTA_RAY, 6.5, 1, 11.5), spawn(helper, OpenSeaAnimals.WHALE_SHARK, 20.5, 1, 11.5));
		stranded.forEach(animal -> animal.setAirSupply(40));
		helper.succeedWhen(() -> stranded.forEach(animal -> check(helper, animal.getHealth() < animal.getMaxHealth(), animal.getName().getString() + " breathes air")));
	}
}
