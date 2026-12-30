package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.forest.Duck;
import com.vailor.wilds.infrastructure.forest.Eagle;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.forest.Moose;
import com.vailor.wilds.infrastructure.forest.Owl;
import com.vailor.wilds.infrastructure.forest.Raccoon;
import com.vailor.wilds.infrastructure.forest.Skunk;
import com.vailor.wilds.infrastructure.forest.Snake;
import com.vailor.wilds.infrastructure.forest.Stink;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.LockCode;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

public final class ForestSmallTest {
	private static final String QUIET_NIGHT = "vailor_wilds_test:quiet_night";

	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static void put(GameTestHelper helper, TestPlayer player, double x, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, 1, z));
		player.teleportTo(at.x, at.y, at.z);
	}

	// ---- Raccoon ----

	private static RandomizableContainerBlockEntity store(GameTestHelper helper, BlockPos pos, Block block) {
		helper.setBlock(pos, block);
		RandomizableContainerBlockEntity store = helper.getBlockEntity(pos, RandomizableContainerBlockEntity.class);
		store.setItem(3, new ItemStack(Items.BREAD, 10));
		return store;
	}

	private static List<ItemEntity> lying(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, new BlockPos(15, 1, 11), 32).stream().toList();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3500)
	public void aRaccoonTakesOnePieceOfFoodAndLeavesItLying(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 1, 23, Blocks.GRASS_BLOCK);
		fill(helper, 18, 1, 9, 20, 1, 13, Blocks.WATER);
		RandomizableContainerBlockEntity locked = store(helper, new BlockPos(8, 2, 8), Blocks.BARREL);
		ItemStack key = new ItemStack(Items.BARREL);
		key.set(DataComponents.LOCK, new LockCode(ItemPredicate.Builder.item()
				.of(helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM), Items.STICK).build()));
		locked.applyComponentsFromItemStack(key);
		locked.setItem(3, new ItemStack(Items.BREAD, 10));
		RandomizableContainerBlockEntity blocked = store(helper, new BlockPos(8, 2, 14), Blocks.CHEST);
		helper.setBlock(new BlockPos(8, 3, 14), Blocks.STONE);
		RandomizableContainerBlockEntity treasure = store(helper, new BlockPos(12, 2, 11), Blocks.CHEST);
		treasure.clearContent();
		treasure.setLootTable(BuiltInLootTables.VILLAGE_PLAINS_HOUSE);
		RandomizableContainerBlockEntity pantry = store(helper, new BlockPos(16, 2, 11), Blocks.CHEST);
		ItemStack heirloom = new ItemStack(Items.APPLE);
		heirloom.set(DataComponents.CUSTOM_NAME, Component.literal("Grandmother's"));
		pantry.setItem(0, heirloom);
		pantry.setItem(1, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
		pantry.setItem(2, new ItemStack(Items.DIAMOND, 3));
		check(helper, locked.isLocked(), "the lock does not lock");
		// The ones it may not open are all nearer than the one it may.
		Raccoon raccoon = spawn(helper, ForestAnimals.RACCOON, 9.5, 2, 11.5);
		helper.onEachTick(() -> {
			int bread = pantry.getItem(3).getCount() + (raccoon.carried().is(Items.BREAD) ? raccoon.carried().getCount() : 0)
					+ lying(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.BREAD)).mapToInt(ItemStack::getCount).sum();
			check(helper, bread == 10, bread + " pieces of bread are left");
			check(helper, locked.getItem(3).getCount() == 10, "picked a lock");
			check(helper, blocked.getItem(3).getCount() == 10, "opened a chest with a stone on its lid");
			check(helper, treasure.getLootTable() != null, "disturbed a treasure");
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, raccoon.isCarrying(), "took nothing yet"))
				.thenWaitUntil(() -> check(helper, raccoon.isWashing(), "does not wash it"))
				.thenWaitUntil(() -> check(helper, lying(helper).size() == 1, "still has it"))
				.thenExecuteFor(800, () -> {
					check(helper, pantry.getItem(3).getCount() == 9, "came back for more");
					check(helper, pantry.getItem(0).getCount() == 1 && pantry.getItem(1).getCount() == 1 && pantry.getItem(2).getCount() == 3,
							"took something precious");
					check(helper, lying(helper).size() == 1 && lying(helper).getFirst().getAge() < 0, "the bread will vanish");
				})
				.thenSucceed();
	}

	/** Whether a goal gets one more tick after its work is done depends on the tick it began, so there are eight of them. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3500)
	public void eightRaccoonsEachTakeOnePieceAndNoneIsLost(GameTestHelper helper) {
		field(helper);
		List<RandomizableContainerBlockEntity> stores = new ArrayList<>();
		List<Raccoon> raccoons = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			int x = 4 + i % 4 * 7;
			int z = 6 + i / 4 * 11;
			stores.add(store(helper, new BlockPos(x, 1, z), Blocks.BARREL));
			raccoons.add(spawn(helper, ForestAnimals.RACCOON, x + 1.5, 1, z + 0.5));
		}
		Set<Raccoon> thieves = new HashSet<>();
		helper.onEachTick(() -> {
			raccoons.stream().filter(Raccoon::isCarrying).forEach(thieves::add);
			int bread = stores.stream().mapToInt(store -> store.getItem(3).getCount()).sum()
					+ raccoons.stream().mapToInt(raccoon -> raccoon.carried().getCount()).sum()
					+ lying(helper).stream().mapToInt(item -> item.getItem().getCount()).sum();
			check(helper, bread == 80, bread + " pieces of bread are left");
		});
		helper.succeedWhen(() -> check(helper, thieves.size() == 8, thieves.size() + " have taken something"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = QUIET_NIGHT, maxTicks = 1300)
	public void aRaccoonLeavesChestsAloneWithoutMobGriefing(GameTestHelper helper) {
		field(helper);
		RandomizableContainerBlockEntity pantry = store(helper, new BlockPos(13, 1, 11), Blocks.CHEST);
		Raccoon raccoon = spawn(helper, ForestAnimals.RACCOON, 11.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(1200, () -> check(helper, pantry.getItem(3).getCount() == 10 && !raccoon.isCarrying(), "stole"))
				.thenSucceed();
	}

	// ---- Owl ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 900)
	public void aTameOwlHuntsPestsAndOnlyPests(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 11.5);
		Owl owl = spawn(helper, ForestAnimals.OWL, 9.5, 1, 11.5);
		owl.tame(owner);
		owl.setOrderedToSit(false);
		LivingEntity pest = helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new BlockPos(16, 1, 9));
		LivingEntity hen = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new BlockPos(14, 1, 13));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !pest.isAlive(), "the silverfish is still there"))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, hen.getHealth() == hen.getMaxHealth(), "it went for a chicken");
					owner.leave();
				})
				.thenSucceed();
	}

	/** Its owner stands by the far pest, so an owl that came along would go for it. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void anOwlToldToStayHomeHuntsOnlyThere(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 13.5, 1, 14.5);
		Owl owl = spawn(helper, ForestAnimals.OWL, 5.5, 1, 11.5);
		owl.tame(owner);
		owl.keeping().order(Order.STAY_HOME);
		LivingEntity far = helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new BlockPos(19, 1, 11));
		List<LivingEntity> near = new ArrayList<>();
		helper.startSequence()
				.thenExecuteFor(400, () -> {
					check(helper, owl.getTarget() != far, "goes for what is out of its range");
					check(helper, far.getHealth() == far.getMaxHealth(), "hurt what is out of its range");
				})
				.thenExecute(() -> near.add(helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new BlockPos(10, 1, 11))))
				.thenWaitUntil(() -> check(helper, !near.getFirst().isAlive(), "does not hunt at home either"))
				.thenExecute(() -> check(helper, far.isAlive(), "went out for the far one"))
				.thenExecute(owner::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 200)
	public void phantomsLeaveSomebodyWithAnOwlAlone(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 11.5);
		Phantom phantom = helper.spawnWithNoFreeWill(EntityTypes.PHANTOM, new BlockPos(12, 6, 11));
		phantom.setTarget(owner);
		Owl owl = spawn(helper, ForestAnimals.OWL, 9.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(20, () -> check(helper, phantom.getTarget() == owner, "minds an owl that is not the player's"))
				.thenExecute(() -> {
					owl.tame(owner);
					owl.setOrderedToSit(false);
				})
				.thenWaitUntil(() -> check(helper, phantom.getTarget() == null, "still after the player"))
				.thenExecute(() -> {
					check(helper, owl.climbOnto(owner), "no room on the shoulder");
					phantom.setTarget(owner);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, phantom.getTarget() == null, "not afraid of an owl on a shoulder");
					owner.leave();
				})
				.thenSucceed();
	}

	/** The commands that set up a picture of a pet on a shoulder. Without speed it cannot stroll off first. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void commandsPutAPetOnEachShoulder(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 11.5);
		var commands = owner.level().getServer().getCommands();
		var console = owner.level().getServer().createCommandSourceStack(helper.getLevel()).withSuppressedOutput();
		for (String pet : List.of("owl", "raccoon")) {
			commands.performPrefixedCommand(console, "execute as " + owner.getScoreboardName()
					+ " at @s run summon vailor_wilds:" + pet + " ~0.8 ~ ~ {RidesShoulder:1b,Tags:[\"pose\"],attributes:[{id:movement_speed,base:0},{id:flying_speed,base:0}]}");
			commands.performPrefixedCommand(console, "execute as " + owner.getScoreboardName()
					+ " at @s run data modify entity @e[tag=pose,type=vailor_wilds:" + pet + ",sort=nearest,limit=1] Owner set from entity @s UUID");
		}
		helper.startSequence()
				.thenWaitUntil(() -> {
					Set<String> up = new HashSet<>();
					up.add(owner.getShoulderEntityLeft().getStringOr("id", ""));
					up.add(owner.getShoulderEntityRight().getStringOr("id", ""));
					check(helper, up.equals(Set.of("vailor_wilds:owl", "vailor_wilds:raccoon")), "on the shoulders: " + up + ", still about: "
							+ helper.getLevel().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(30)).stream()
							.map(mob -> mob.getType().toShortString() + " " + mob.distanceTo(owner)).toList());
				})
				.thenExecute(owner::leave)
				.thenSucceed();
	}

	// ---- Moose ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void aMooseSwimsWithItsRider(GameTestHelper helper) {
		sea(helper);
		TestPlayer rider = TestPlayer.join(helper, 8.5, 7, 11.5);
		Moose moose = spawn(helper, ForestAnimals.MOOSE, 8.5, 5, 11.5);
		moose.tame(rider);
		moose.setOrderedToSit(false);
		ForestTest.use(rider, moose, new ItemStack(Items.SADDLE));
		ForestTest.use(rider, moose, ItemStack.EMPTY);
		check(helper, rider.getVehicle() == moose, "not riding");
		double surface = helper.absoluteVec(new Vec3(0, 7, 0)).y;
		helper.startSequence()
				.thenIdle(60)
				.thenExecuteFor(100, () -> {
					check(helper, rider.getVehicle() == moose, "threw its rider");
					check(helper, moose.getY() > surface - 2, "sinks");
					check(helper, !rider.isUnderWater(), "the rider goes under");
				})
				.thenExecute(() -> {
					rider.stopRiding();
					rider.leave();
				})
				.thenSucceed();
	}

	/** Four of them, for each sets out only now and then, and may stop to graze on the way. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 5000)
	public void aMooseWadesInToFeed(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 3, 3, 29, 3, 20, Blocks.WATER);
		List<Moose> herd = Stream.of(3.5, 8.5, 13.5, 18.5).map(z -> spawn(helper, ForestAnimals.MOOSE, 8.5, 4, z)).toList();
		helper.succeedWhen(() -> check(helper, herd.stream().anyMatch(moose -> moose.isInWater()
				&& moose.hasPose(Gestures.LOW)), "not feeding in the pond"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aMooseWarnsBeforeItCharges(GameTestHelper helper) {
		field(helper);
		Moose moose = spawn(helper, ForestAnimals.MOOSE, 6.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, moose.getTarget() == player, "does not mind"))
				.thenExecuteFor(30, () -> check(helper, player.getHealth() == player.getMaxHealth(), "no warning"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "missed someone standing still"))
				.thenExecute(() -> {
					check(helper, player.getHealth() >= player.getMaxHealth() - 9, "too hard a blow");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Eagle ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3000)
	public void anEagleDivesOnARabbitAndLeavesTheRest(GameTestHelper helper) {
		field(helper);
		List<Rabbit> rabbits = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			rabbits.add(helper.spawnWithNoFreeWill(EntityTypes.RABBIT, new BlockPos(16 + i % 2 * 3, 1, 5 + 3 * i)));
		}
		Eagle eagle = spawn(helper, ForestAnimals.EAGLE, 6.5, 1, 11.5);
		eagle.setAppetite(new Appetite(0));
		double ground = eagle.getY();
		double[] highest = {ground};
		helper.onEachTick(() -> highest[0] = Math.max(highest[0], eagle.getY()));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, alive(rabbits) == 4, "caught nothing yet"))
				.thenExecute(() -> check(helper, highest[0] > ground + 4 && !eagle.isHungry(), "it did not dive"))
				.thenExecuteFor(900, () -> {
					eagle.setAppetite(new Appetite(0));
					check(helper, alive(rabbits) >= 2, "wiped out the rabbits");
				})
				.thenSucceed();
	}

	private static long alive(List<? extends LivingEntity> animals) {
		return animals.stream().filter(LivingEntity::isAlive).count();
	}

	// ---- Skunk ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 500)
	public void aSkunkWarnsThenSpraysAndWaterWashesItOff(GameTestHelper helper) {
		field(helper);
		Skunk skunk = spawn(helper, ForestAnimals.SKUNK, 8.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		LivingEntity sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(24, 1, 11));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, skunk.hasPose(Gestures.THREAT), "does not mind"))
				.thenExecuteFor(40, () -> check(helper, !player.hasEffect(Stink.STINK), "no warning"))
				.thenWaitUntil(() -> check(helper, player.hasEffect(Stink.STINK), "did not spray"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "it hurts");
					put(helper, player, 22.5, 11.5);
				})
				.thenWaitUntil(() -> check(helper, sheep.distanceTo(player) > 5, "the sheep does not smell anything"))
				.thenExecute(() -> helper.setBlock(new BlockPos(22, 1, 11), Blocks.WATER))
				.thenWaitUntil(() -> check(helper, !player.hasEffect(Stink.STINK), "it does not wash off"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "it did hurt");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 300)
	public void aSprayedMonsterForgetsWhomItWasAfter(GameTestHelper helper) {
		field(helper);
		TestPlayer player = TestPlayer.join(helper, 20.5, 1, 11.5);
		Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(10, 1, 11));
		helper.startSequence()
				// It stands still, but chooses whom to hunt by itself, as in the game.
				.thenWaitUntil(() -> check(helper, husk.getTarget() == player, "does not hunt the player"))
				.thenExecute(() -> spawn(helper, ForestAnimals.SKUNK, 8.5, 1, 11.5))
				.thenWaitUntil(() -> check(helper, husk.hasEffect(Stink.STINK), "not sprayed"))
				.thenIdle(2)
				.thenExecuteFor(80, () -> check(helper, husk.getTarget() == null, "still after the player"))
				.thenExecute(() -> {
					check(helper, husk.getHealth() == husk.getMaxHealth(), "it hurts");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Snake ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void anAdderHissesFirstAndItsBiteDoesNotKill(GameTestHelper helper) {
		field(helper);
		Snake adder = spawn(helper, ForestAnimals.SNAKE, 8.5, 1, 11.5);
		adder.setVariant(Snake.ADDER);
		TestPlayer player = TestPlayer.join(helper, 10, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, adder.hasPose(Gestures.THREAT), "does not mind"))
				.thenExecuteFor(35, () -> check(helper, player.getHealth() == player.getMaxHealth(), "no warning"))
				.thenWaitUntil(() -> check(helper, player.hasEffect(MobEffects.POISON), "did not bite"))
				.thenWaitUntil(() -> check(helper, !player.hasEffect(MobEffects.POISON), "still poisoned"))
				.thenExecute(() -> {
					check(helper, player.getHealth() >= player.getMaxHealth() - 7, "lost " + (player.getMaxHealth() - player.getHealth()));
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aGrassSnakePlaysDead(GameTestHelper helper) {
		field(helper);
		Snake snake = spawn(helper, ForestAnimals.SNAKE, 8.5, 1, 11.5);
		snake.setVariant(Snake.GRASS_SNAKE);
		TestPlayer player = TestPlayer.join(helper, 10, 1, 11.5);
		Vec3[] lay = {null};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, snake.hasPose(Gestures.HIGH), "does not play dead"))
				.thenIdle(5)
				.thenExecute(() -> lay[0] = snake.position())
				.thenExecuteFor(80, () -> check(helper, snake.position().distanceTo(lay[0]) < 0.3, "a dead snake moved"))
				.thenWaitUntil(() -> check(helper, snake.distanceTo(player) > 4, "it never comes back to life"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "it bit");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Duck ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 600)
	public void ducklingsWalkInALine(GameTestHelper helper) {
		field(helper);
		Duck hen = spawn(helper, ForestAnimals.DUCK, 8.5, 1, 11.5);
		List<Duck> brood = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			brood.add(spawn(helper, ForestAnimals.DUCK, 10.5 + i, 1, 11.5));
			brood.get(i).setBaby(true);
		}
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, brood.stream().noneMatch(young -> young.ahead() == null), "one walks alone");
					check(helper, brood.stream().map(Duck::ahead).distinct().count() == 4, "two behind the same duck");
					check(helper, brood.stream().filter(young -> young.ahead() == hen).count() == 1, "nobody behind the hen");
				})
				.thenExecute(() -> brood.forEach(young -> {
					Duck next = young;
					for (int i = 0; i < 4 && next != hen; i++) {
						next = next.ahead();
					}
					check(helper, next == hen, "the line does not lead to the hen");
				}))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aStartledDuckFliesOffAndLandsUnhurt(GameTestHelper helper) {
		riverbank(helper);
		Duck duck = fed(spawn(helper, ForestAnimals.DUCK, 6.5, 4, 11.5));
		Vec3 from = helper.absoluteVec(new Vec3(6.5, 4, 11.5));
		TestPlayer[] player = {null};
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					check(helper, !duck.isFlying(), "startled by nothing");
					player[0] = TestPlayer.join(helper, 4.5, 4, 11.5);
				})
				.thenWaitUntil(() -> check(helper, duck.isFlying() && duck.getY() > from.y + 1.5, "stays on the ground"))
				.thenWaitUntil(() -> check(helper, !duck.isFlying() && (duck.onGround() || duck.isInWater()), "still in the air"))
				.thenExecute(() -> {
					check(helper, duck.position().distanceTo(from) > 6, "came down where it was");
					check(helper, duck.getHealth() == duck.getMaxHealth(), "hurt itself");
					player[0].leave();
				})
				.thenSucceed();
	}
}
