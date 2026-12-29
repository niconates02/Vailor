package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.jungle.Macaw;
import com.vailor.wilds.infrastructure.jungle.Monkey;
import com.vailor.wilds.infrastructure.pets.PickFruit;
import com.vailor.wilds.infrastructure.pets.ShoulderPet;
import com.vailor.wilds.infrastructure.pets.Shoulders;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pets on shoulders, thieving and helpful hands, and the watchful macaw. No pet and no item may ever get lost. */
public final class PetsTest {
	private static final double X = 10.5;
	private static final double Z = 11.5;

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static AABB field(GameTestHelper helper) {
		return helper.getBounds().inflate(8);
	}

	private static <T extends ShoulderPet> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double z) {
		T pet = spawn(helper, type, x, 1, z);
		pet.tame(owner);
		return pet;
	}

	private static List<Monkey> monkeys(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Monkey.class, field(helper), Monkey::isAlive);
	}

	private static boolean hasPassenger(TestPlayer player) {
		return !player.getShoulderEntityLeft().isEmpty();
	}

	/** Puts a monkey on the player's shoulder and lets the game's grace time pass. */
	private static net.minecraft.gametest.framework.GameTestSequence aboard(GameTestHelper helper, TestPlayer player) {
		Monkey monkey = pet(helper, JungleAnimals.MONKEY, player, X + 1, Z);
		monkey.setCustomName(Component.literal("Bobo"));
		monkey.setVariant(2);
		return helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					monkey.setRidesShoulder(true);
					check(helper, monkey.climbOnto(player), "did not climb up");
				})
				.thenIdle(25)
				.thenExecute(() -> {
					check(helper, hasPassenger(player) && monkeys(helper).isEmpty(), "it should be on the shoulder only");
					Shoulders.Riders riders = player.getAttached(Shoulders.RIDERS);
					check(helper, riders != null && riders.left().orElseThrow().type() == JungleAnimals.MONKEY
							&& riders.left().orElseThrow().variant() == 2, "screens are not told who rides there");
				});
	}

	private static void checkSameMonkey(GameTestHelper helper, TestPlayer owner) {
		List<Monkey> all = monkeys(helper);
		check(helper, all.size() == 1, "expected one monkey, found " + all.size());
		Monkey monkey = all.getFirst();
		check(helper, monkey.isOwnedBy(owner) && monkey.variant() == 2 && monkey.hasCustomName(), "it is not the same monkey");
	}

	// ---- Shoulders ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void crouchAndEmptyHandTakesItUp(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Monkey monkey = pet(helper, JungleAnimals.MONKEY, player, X + 1, Z);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> monkey.mobInteract(player, InteractionHand.MAIN_HAND))
				.thenExecute(() -> check(helper, monkey.isOrderedToSit() && !hasPassenger(player), "a plain click makes it sit"))
				.thenExecute(() -> player.sneak(true))
				.thenIdle(2)
				.thenExecute(() -> monkey.mobInteract(player, InteractionHand.MAIN_HAND))
				.thenExecute(() -> {
					check(helper, hasPassenger(player) && monkey.isRemoved(), "it did not climb up");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void staysThroughHopsAndIsSetDownByCrouching(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Vec3 above = helper.absoluteVec(new Vec3(X, 3.4, Z));
		aboard(helper, player)
				.thenExecute(() -> player.teleportTo(above.x, above.y, above.z))
				.thenIdle(20)
				.thenExecute(() -> check(helper, player.onGround() && hasPassenger(player), "fell off at a hop"))
				.thenExecute(() -> {
					player.sneak(true);
					player.teleportTo(above.x, above.y, above.z);
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, !hasPassenger(player), "still up there");
					checkSameMonkey(helper, player);
					check(helper, !monkeys(helper).getFirst().ridesShoulder(), "it should stay down");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void logsOutAndBackInWithTheOwner(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		aboard(helper, player)
				.thenExecute(player::leave)
				.thenIdle(3)
				.thenExecute(() -> {
					CompoundTag saved = helper.getLevel().getServer().getPlayerList()
							.loadPlayerData(player.nameAndId()).orElseThrow();
					CompoundTag monkey = saved.getCompoundOrEmpty("ShoulderEntityLeft");
					check(helper, monkey.getStringOr("id", "").equals("vailor_wilds:monkey")
							&& monkey.getIntOr("Variant", -1) == 2 && monkey.contains("Owner"), "not saved with the player: " + monkey);
					check(helper, monkeys(helper).isEmpty(), "a second monkey stayed behind");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void survivesItsOwnersDeath(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		aboard(helper, player)
				.thenExecute(() -> player.kill(helper.getLevel()))
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, !hasPassenger(player), "still on a dead player");
					checkSameMonkey(helper, player);
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void travelsToAnotherDimensionAndBack(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		ServerLevel home = helper.getLevel();
		ServerLevel nether = home.getServer().getLevel(Level.NETHER);
		Vec3 back = player.position();
		// Above the bedrock roof, where nothing is in the way.
		BlockPos stand = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
		aboard(helper, player)
				.thenExecute(() -> {
					nether.setBlockAndUpdate(stand.below(), Blocks.STONE.defaultBlockState());
					player.teleport(new TeleportTransition(nether, Vec3.atBottomCenterOf(stand), Vec3.ZERO, 0, 0,
							TeleportTransition.DO_NOTHING));
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, player.level() == nether, "the player did not travel");
					check(helper, hasPassenger(player) && player.getAttached(Shoulders.RIDERS) != null, "lost on the way there");
					player.teleport(new TeleportTransition(home, back, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
				})
				.thenIdle(30)
				.thenExecute(() -> {
					nether.removeBlock(stand.below(), false);
					check(helper, hasPassenger(player) && monkeys(helper).isEmpty(), "lost on the way back");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void leavesInWaterAndReturnsOnLand(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 16, 1, 3, 29, 3, 20, Blocks.WATER);
		TestPlayer player = TestPlayer.join(helper, X, 4, Z);
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, X + 1, 4, Z);
		monkey.tame(player);
		monkey.setRidesShoulder(true);
		Vec3 pool = helper.absoluteVec(new Vec3(18.5, 1, Z));
		Vec3 land = player.position();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> check(helper, monkey.climbOnto(player), "did not climb up"))
				.thenIdle(25)
				.thenExecute(() -> player.teleportTo(pool.x, pool.y, pool.z))
				.thenIdle(5)
				.thenExecute(() -> check(helper, !hasPassenger(player) && monkeys(helper).size() == 1, "should have let go in the water"))
				.thenExecute(() -> player.teleportTo(land.x, land.y, land.z))
				.thenWaitUntil(() -> check(helper, hasPassenger(player) && monkeys(helper).isEmpty(), "did not come back up"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Thieves ----

	private static int count(GameTestHelper helper, TestPlayer player, Item item) {
		int count = player.getInventory().countItem(item);
		for (Monkey monkey : monkeys(helper)) {
			count += monkey.carried().is(item) ? monkey.carried().getCount() : 0;
		}
		for (ItemEntity lying : helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper), ItemEntity::isAlive)) {
			count += lying.getItem().is(item) ? lying.getItem().getCount() : 0;
		}
		return count;
	}

	/** Turns its back to the monkey, which waits to the east. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void snatchesPlainFoodAndAlwaysLetsItFall(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, X + 5, 1, Z);
		boolean[] stole = {false};
		helper.onEachTick(() -> {
			if (!helper.getLevel().players().contains(player)) {
				return;
			}
			Vec3 away = player.position().scale(2).subtract(monkey.position());
			player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.FEET, away);
			stole[0] |= monkey.isCarrying();
			check(helper, count(helper, player, Items.BREAD) == 3, "bread was lost or doubled");
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, stole[0], "never took the bread"))
				.thenWaitUntil(() -> check(helper, !monkey.isCarrying(), "never let go of the bread"))
				.thenIdle(5)
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void neverTakesAnythingPrecious(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, X + 1, 1, Z);
		ItemStack named = new ItemStack(Items.BREAD);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Grandmother's bread"));
		for (ItemStack stack : List.of(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.IRON_PICKAXE),
				new ItemStack(Items.IRON_HELMET), new ItemStack(Items.ELYTRA), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
				new ItemStack(Items.SHULKER_BOX), new ItemStack(Items.DIAMOND), named)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			check(helper, !monkey.snatch(player, InteractionHand.MAIN_HAND) && !stack.isEmpty(), "took " + stack);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		check(helper, monkey.snatch(player, InteractionHand.MAIN_HAND), "refused plain bread");
		check(helper, !monkey.snatch(player, InteractionHand.MAIN_HAND), "took a second piece");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void aThiefGivesItBackWhenHurtFedKilledOrReloaded(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 25.5, 1, Z);
		for (int i = 0; i < 4; i++) {
			Monkey monkey = spawn(helper, JungleAnimals.MONKEY, 4.5 + 3 * i, 1, 5.5);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
			check(helper, monkey.snatch(player, InteractionHand.MAIN_HAND), "refused bread");
			switch (i) {
				case 0 -> monkey.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1);
				case 1 -> {
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
					monkey.mobInteract(player, InteractionHand.MAIN_HAND);
				}
				case 2 -> monkey.kill(helper.getLevel());
				default -> {
					Monkey loaded = saveAndLoad(helper, monkey);
					check(helper, loaded.carried().is(Items.BREAD), "forgot the bread over a restart");
					monkey.putDown();
				}
			}
			check(helper, !monkey.isCarrying(), "still holds it, case " + i);
		}
		int lying = helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper), item -> item.getItem().is(Items.BREAD))
				.stream().mapToInt(item -> item.getItem().getCount()).sum();
		check(helper, lying == 4, "expected four loaves on the ground, found " + lying);
		player.leave();
		helper.succeed();
	}

	// ---- Helpers ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 800)
	public void fetchesWhatLiesAround(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		pet(helper, JungleAnimals.MONKEY, player, X + 1, Z);
		Vec3 there = helper.absoluteVec(new Vec3(X + 8, 1.2, Z));
		ItemStack find = new ItemStack(Items.DIAMOND, 5);
		find.set(DataComponents.CUSTOM_NAME, Component.literal("Fifth of May"));
		helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), there.x, there.y, there.z, find, 0, 0, 0));
		helper.onEachTick(() -> check(helper, player.isRemoved() || count(helper, player, Items.DIAMOND) == 5, "diamonds were lost or doubled"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.DIAMOND) == 5, "did not bring them"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	/** The pod hangs five blocks up a trunk. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2000)
	public void climbsForCocoaAndLeavesThePlant(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 17, 1, 11, 17, 7, 11, Blocks.JUNGLE_LOG);
		BlockPos pod = new BlockPos(16, 5, 11);
		helper.setBlock(pod, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2).setValue(CocoaBlock.FACING, Direction.EAST));
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Monkey monkey = pet(helper, JungleAnimals.MONKEY, player, X + 1, Z);
		// Or it may stroll out of sight of the pod for good.
		monkey.getGoalSelector().removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
		boolean[] climbed = {false};
		helper.onEachTick(() -> climbed[0] |= monkey.isClimbing());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.COCOA_BEANS) > 0,
						"brought no beans; climbed: " + climbed[0] + ", pod: " + helper.getBlockState(pod)
								+ ", holds " + monkey.carried() + " at " + helper.relativeVec(monkey.position())))
				.thenExecute(() -> {
					check(helper, climbed[0], "never climbed");
					helper.assertBlockPresent(Blocks.COCOA, pod);
					player.leave();
				})
				.thenSucceed();
	}

	/** Somebody breaks the pod while the monkey is on its way, and the game ticks a finished goal once more. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void losingTheFruitOnTheWayIsHarmless(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(new BlockPos(14, 1, 11), Blocks.JUNGLE_LOG);
		BlockPos pod = new BlockPos(13, 1, 11);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Monkey monkey = pet(helper, JungleAnimals.MONKEY, player, 12.5, Z);
		for (boolean broken : new boolean[] {true, false}) {
			helper.setBlock(pod, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2).setValue(CocoaBlock.FACING, Direction.EAST));
			PickFruit goal = new PickFruit(monkey, 1);
			boolean started = false;
			for (int i = 0; i < 5000 && !started; i++) {
				started = goal.canUse();
			}
			check(helper, started, "did not notice the pod");
			goal.start();
			if (broken) {
				helper.setBlock(pod, Blocks.AIR);
			}
			goal.tick();
			goal.tick();
			check(helper, !goal.canContinueToUse(), "goes on without a fruit");
			goal.stop();
			goal.tick();
		}
		check(helper, helper.getBlockState(pod).getValue(CocoaBlock.AGE) == 0, "the second pod was not picked");
		check(helper, monkey.carried().is(Items.COCOA_BEANS), "it let the beans fall");
		player.leave();
		helper.succeed();
	}

	// ---- The watch ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void aTameMacawCallsOutMonstersOnly(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, X, 1, Z);
		Macaw macaw = pet(helper, JungleAnimals.MACAW, player, X + 1, Z);
		Macaw wild = spawn(helper, JungleAnimals.MACAW, X, 1, Z + 2);
		macaw.setOrderedToSit(true);
		helper.spawn(EntityTypes.COW, new BlockPos(14, 1, 11));
		helper.startSequence()
				.thenIdle(50)
				.thenExecute(() -> check(helper, macaw.lastWarnedOf() == null, "cried wolf over a cow"))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(20, 1, 11)))
				.thenWaitUntil(() -> check(helper, macaw.lastWarnedOf() == EntityTypes.HUSK, "kept quiet about a husk"))
				.thenExecute(() -> {
					check(helper, wild.lastWarnedOf() == null, "a wild one warns nobody");
					player.leave();
				})
				.thenSucceed();
	}
}
