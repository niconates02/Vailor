package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.DUSK;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.dappled.Crayfish;
import com.vailor.wilds.infrastructure.dappled.DappledAnimals;
import com.vailor.wilds.infrastructure.dappled.DappledFood;
import com.vailor.wilds.infrastructure.dappled.GiantSalamander;
import com.vailor.wilds.infrastructure.dappled.Goose;
import com.vailor.wilds.infrastructure.dappled.Lynx;
import com.vailor.wilds.infrastructure.dappled.RedSalmon;
import com.vailor.wilds.infrastructure.dappled.Turkey;
import com.vailor.wilds.infrastructure.forest.Bear;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The woods where it is always autumn, and the river beside them. */
public final class DappledForestTest {
	private static void meadow(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static void tree(GameTestHelper helper) {
		fill(helper, 18, 5, 10, 22, 5, 14, Blocks.OAK_LEAVES);
		fill(helper, 20, 1, 12, 20, 4, 12, Blocks.OAK_LOG);
	}

	// ---- Turkeys ----

	@GameTest(structure = FIELD, skyAccess = true, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void turkeysFlyUpIntoTheTreesToSleep(GameTestHelper helper) {
		meadow(helper);
		tree(helper);
		List<Turkey> flock = List.of(spawn(helper, DappledAnimals.TURKEY, 10.5, 1, 11.5), spawn(helper, DappledAnimals.TURKEY, 11.5, 1, 13.5));
		helper.startSequence()
				.thenWaitUntil(() -> flock.forEach(bird -> check(helper, bird.isResting() && helper.relativeVec(bird.position()).y > 5.9,
						"at height " + helper.relativeVec(bird.position()).y + ", asleep: " + bird.isResting())))
				.thenExecuteFor(100, () -> flock.forEach(bird -> check(helper, bird.isResting() && bird.onGround(), "fell out")))
				.thenSucceed();
	}

	/** Its middle is under the sky, but its shoulder is under the lowest leaves. */
	@GameTest(structure = FIELD, skyAccess = true, padding = FAR_APART, environment = NIGHT, maxTicks = 600)
	public void aTurkeyCloseToATreeGetsRoundItsLeaves(GameTestHelper helper) {
		meadow(helper);
		tree(helper);
		Turkey bird = spawn(helper, DappledAnimals.TURKEY, 17.8, 1, 12.5);
		helper.onEachTick(() -> {
			// It may not stroll off to an easier place first.
			if (bird.onGround() && helper.relativeVec(bird.position()).y < 1.1) {
				Vec3 start = helper.absoluteVec(new Vec3(17.8, 1, 12.5));
				bird.setPos(start.x, bird.getY(), start.z);
			}
		});
		helper.succeedWhen(() -> check(helper, bird.isResting() && helper.relativeVec(bird.position()).y > 5.9,
				"at height " + helper.relativeVec(bird.position()).y));
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = FAR_APART, environment = DAY, maxTicks = 1000)
	public void byDayATurkeyComesDownAgain(GameTestHelper helper) {
		meadow(helper);
		tree(helper);
		Turkey bird = spawn(helper, DappledAnimals.TURKEY, 19.5, 6, 11.5);
		helper.succeedWhen(() -> check(helper, helper.relativeVec(bird.position()).y < 1.1 && bird.onGround() && bird.getHealth() == bird.getMaxHealth(),
				"still up there"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 600)
	public void aTomOpensHisTailAtWhoeverComesNear(GameTestHelper helper) {
		meadow(helper);
		Turkey tom = spawn(helper, DappledAnimals.TURKEY, 10.5, 1, 11.5);
		Turkey hen = spawn(helper, DappledAnimals.TURKEY, 12.5, 1, 11.5);
		tom.setVariant(Turkey.TOM);
		hen.setVariant(Turkey.HEN);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 14);
		helper.onEachTick(() -> {
			player.teleportTo(tom.getX() + 2, tom.getY(), tom.getZ() + 2);
			check(helper, !hen.hasPose(Gestures.THREAT), "a hen has no fan");
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tom.hasPose(Gestures.THREAT), "never opens it"))
				.thenExecute(player::leave)
				.thenWaitUntil(() -> check(helper, !tom.hasPose(Gestures.THREAT), "never closes it"))
				.thenSucceed();
	}

	// ---- Lynx ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 2400)
	public void aLynxCreepsLeapsAndLeavesTheRest(GameTestHelper helper) {
		meadow(helper);
		Lynx lynx = spawn(helper, DappledAnimals.LYNX, 5.5, 1, 11.5);
		List<LivingEntity> chickens = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			chickens.add(helper.spawn(EntityTypes.CHICKEN, new Vec3(18.5 + i, 1, 10.5 + i % 2)));
		}
		boolean[] seen = new boolean[2];
		helper.onEachTick(() -> {
			seen[0] |= lynx.hasPose(Gestures.LOW);
			seen[1] |= lynx.getTarget() != null && !lynx.onGround() && lynx.getDeltaMovement().horizontalDistance() > 0.2;
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chickens.stream().anyMatch(one -> !one.isAlive()), "caught nothing, target " + lynx.getTarget()))
				.thenExecute(() -> check(helper, seen[0] && seen[1] && !lynx.isHungry(), "crept " + seen[0] + ", leapt " + seen[1]))
				.thenExecuteFor(200, () -> check(helper, chickens.stream().filter(LivingEntity::isAlive).count() == 3, "one is a meal"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 600)
	public void aLynxKeepsAwayFromPeople(GameTestHelper helper) {
		meadow(helper);
		Lynx lynx = fed(spawn(helper, DappledAnimals.LYNX, 12.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		helper.succeedWhen(() -> {
			check(helper, lynx.distanceTo(player) > 11, "stays at " + lynx.distanceTo(player));
			player.leave();
		});
	}

	// ---- Geese ----

	@GameTest(structure = FIELD, skyAccess = true, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void geeseFlyInAVAndComeBack(GameTestHelper helper) {
		riverbank(helper);
		List<Goose> flock = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			flock.add(spawn(helper, DappledAnimals.GOOSE, 18.5 + i, 4, 10.5 + i % 2 * 2));
		}
		Goose leader = flock.get(0);
		ChunkPos middle = ChunkPos.containing(helper.absolutePos(new BlockPos(16, 1, 12)));
		ChunkPos.rangeClosed(middle, 4).forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), true));
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(leader::startFlying)
				.thenWaitUntil(() -> check(helper, flock.stream().allMatch(Goose::isFlying), "somebody stays behind"))
				.thenWaitUntil(() -> check(helper, helper.relativeVec(leader.position()).y > 15, "flies no higher than " + helper.relativeVec(leader.position()).y))
				.thenWaitUntil(() -> {
					Vec3 ahead = leader.getDeltaMovement().multiply(1, 0, 1).normalize();
					for (Goose goose : flock) {
						if (goose != leader) {
							Vec3 to = goose.position().subtract(leader.position());
							double back = -to.dot(ahead);
							double aside = to.multiply(1, 0, 1).add(ahead.scale(back)).length();
							check(helper, back > 0.8 && back < 9 && aside > 0.6 && aside < 8, "one is " + back + " behind and " + aside + " aside");
						}
					}
				})
				.thenWaitUntil(() -> check(helper, flock.stream().noneMatch(Goose::isFlying),
						"still up: " + flock.stream().filter(Goose::isFlying).map(goose -> helper.relativeVec(goose.position()).toString()).toList()))
				.thenExecute(() -> flock.forEach(goose -> check(helper, goose.isAlive() && helper.relativeVec(goose.position()).y < 6
						&& helper.getBounds().inflate(6).contains(goose.position()) && goose.getHealth() == goose.getMaxHealth(),
						"one came down at " + helper.relativeVec(goose.position()))))
				.thenExecute(() -> ChunkPos.rangeClosed(middle, 4).forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), false)))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void nearTheGoslingsAGooseHissesAndThenBites(GameTestHelper helper) {
		meadow(helper);
		Goose goose = spawn(helper, DappledAnimals.GOOSE, 12.5, 1, 11.5);
		Goose gosling = spawn(helper, DappledAnimals.GOOSE, 13.5, 1, 11.5);
		gosling.setBaby(true);
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, goose.hasPose(Gestures.THREAT), "never hisses"))
				.thenExecute(() -> check(helper, player.getHealth() == player.getMaxHealth(), "bites at once"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "never bites"))
				.thenExecute(player::leave)
				.thenWaitUntil(() -> check(helper, !goose.hasPose(Gestures.THREAT), "never calms down"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void geeseSleepOnTheWater(GameTestHelper helper) {
		riverbank(helper);
		Goose goose = spawn(helper, DappledAnimals.GOOSE, 20.5, 4, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, goose.isResting() && goose.isInWater(), "awake"))
				.thenExecuteFor(60, () -> check(helper, helper.relativeVec(goose.position()).y > 3, "sinks"))
				.thenSucceed();
	}

	// ---- In the river ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void byDayASalamanderLiesOnTheBottom(GameTestHelper helper) {
		sea(helper);
		GiantSalamander one = fed(spawn(helper, DappledAnimals.GIANT_SALAMANDER, 12.5, 4, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, one.isResting() && helper.relativeVec(one.position()).y < 1.2, "swims about"))
				.thenExecuteFor(200, () -> check(helper, one.isResting() && one.isAlive(), "restless"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 2400)
	public void byNightASalamanderEatsCrayfish(GameTestHelper helper) {
		sea(helper);
		GiantSalamander hunter = spawn(helper, DappledAnimals.GIANT_SALAMANDER, 10.5, 1, 11.5);
		List<Crayfish> crayfish = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			crayfish.add(spawn(helper, DappledAnimals.CRAYFISH, 14.5 + i, 1, 10.5 + i % 2 * 2));
		}
		helper.succeedWhen(() -> check(helper, crayfish.stream().filter(LivingEntity::isAlive).count() == 3 && !hunter.isHungry(), "ate nothing"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 600)
	public void aCrayfishBacksAwayWithItsClawsUp(GameTestHelper helper) {
		sea(helper);
		Crayfish crayfish = spawn(helper, DappledAnimals.CRAYFISH, 12.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 11, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, crayfish.hasPose(Gestures.THREAT), "not afraid"))
				.thenWaitUntil(() -> {
					check(helper, crayfish.distanceTo(player) > 3.5, "stays at " + crayfish.distanceTo(player));
					Vec3 to = player.position().subtract(crayfish.position()).multiply(1, 0, 1).normalize();
					check(helper, crayfish.getForward().dot(to) > 0.8, "turns its back");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void byDayACrayfishSitsByAStone(GameTestHelper helper) {
		sea(helper);
		helper.setBlock(16, 1, 11, Blocks.STONE);
		Crayfish crayfish = spawn(helper, DappledAnimals.CRAYFISH, 12.5, 1, 11.5);
		helper.succeedWhen(() -> check(helper, crayfish.isResting() && helper.relativeVec(crayfish.position()).distanceTo(new Vec3(16.5, 1, 11.5)) < 2.2,
				"sits at " + helper.relativeVec(crayfish.position())));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 100)
	public void aCrayfishIsCaughtByHandAndPinchesTheClumsy(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 11, 1, 11.5);
		for (boolean careful : new boolean[] {true, false}) {
			Crayfish crayfish = spawn(helper, DappledAnimals.CRAYFISH, 12.5, 1, 11.5);
			player.setPose(careful ? Pose.CROUCHING : Pose.STANDING);
			crayfish.mobInteract(player, InteractionHand.MAIN_HAND);
			check(helper, crayfish.isRemoved() && player.getMainHandItem().is(DappledFood.CRAYFISH), "not caught");
			check(helper, player.getHealth() == player.getMaxHealth() == careful, careful ? "pinched the careful" : "spared the clumsy");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
		player.leave();
		helper.succeed();
	}

	/** Up a step in the river, one after another. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3000)
	public void redSalmonLeapUpAStepAndTheOthersFollow(GameTestHelper helper) {
		fill(helper, 0, 0, 6, 31, 5, 17, Blocks.STONE);
		fill(helper, 2, 1, 8, 15, 2, 15, Blocks.WATER);
		fill(helper, 16, 1, 8, 29, 3, 15, Blocks.WATER);
		fill(helper, 2, 3, 8, 15, 5, 15, Blocks.AIR);
		fill(helper, 16, 4, 8, 29, 5, 15, Blocks.AIR);
		// The upper pool runs over into the lower one, so the stream says which way is up.
		List<RedSalmon> run = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			run.add(spawn(helper, DappledAnimals.RED_SALMON, 10.5 + i, 1.5, 11.5));
		}
		Set<RedSalmon> leapt = new HashSet<>();
		helper.onEachTick(() -> run.forEach(fish -> {
			if (fish.hasJustLeapt(2)) {
				leapt.add(fish);
			}
		}));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, leapt.size() >= 3, leapt.size() + " leapt"))
				.thenWaitUntil(() -> run.forEach(fish -> check(helper, fish.isInWater() && fish.isAlive(), "one lies on the bank")))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 2400)
	public void aBearComesForTheSalmon(GameTestHelper helper) {
		riverbank(helper);
		Bear bear = spawn(helper, ForestAnimals.BEAR, 4.5, 4, 11.5);
		List<RedSalmon> run = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			run.add(spawn(helper, DappledAnimals.RED_SALMON, 15.5 + i % 2, 2, 8.5 + i));
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, run.stream().anyMatch(fish -> !fish.isAlive()) || !bear.isHungry(), "no catch"))
				.thenExecute(() -> check(helper, !bear.isHungry() && run.stream().filter(LivingEntity::isAlive).count() >= 4, "not one fish for one bear"))
				.thenSucceed();
	}

	// ---- All of them ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void theyLiveThereAreSavedAndHaveYoung(GameTestHelper helper) {
		meadow(helper);
		Map<EntityType<? extends WildAnimal>, MobCategory> all = Map.of(DappledAnimals.LYNX, MobCategory.CREATURE, DappledAnimals.TURKEY, MobCategory.CREATURE,
				DappledAnimals.GOOSE, MobCategory.CREATURE, DappledAnimals.GIANT_SALAMANDER, MobCategory.CREATURE,
				DappledAnimals.CRAYFISH, MobCategory.WATER_AMBIENT, DappledAnimals.RED_SALMON, MobCategory.WATER_AMBIENT);
		all.forEach((type, category) -> check(helper, spawnsIn(helper, type, category, Biomes.DAPPLED_FOREST) && !spawnsIn(helper, type, category, Biomes.DESERT),
				type.getDescriptionId() + " lives in the wrong place"));
		Map<EntityType<? extends WildAnimal>, Item> foods = Map.of(DappledAnimals.LYNX, Items.RABBIT, DappledAnimals.TURKEY, Items.WHEAT_SEEDS,
				DappledAnimals.GOOSE, Items.WHEAT_SEEDS);
		int row = 0;
		for (Map.Entry<EntityType<? extends WildAnimal>, Item> entry : foods.entrySet()) {
			row++;
			for (int i = 0; i < 2; i++) {
				WildAnimal parent = fed(spawn(helper, entry.getKey(), 6.5 + i, 1, 6 * row - 2));
				parent.setVariant(1);
				check(helper, saveAndLoad(helper, parent).variant() == 1, "look lost when saved");
				check(helper, parent.isFood(new ItemStack(entry.getValue())), entry.getKey().getDescriptionId() + " refuses its food");
				parent.setInLove(null);
			}
		}
		helper.succeedWhen(() -> foods.keySet().forEach(type -> check(helper, helper.getEntities(type).stream().anyMatch(WildAnimal::isBaby),
				"no young " + type.getDescriptionId())));
	}
}
