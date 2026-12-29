package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.domain.pets.Tint;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.PetGoods;
import com.vailor.wilds.infrastructure.pets.home.Chameleon;
import com.vailor.wilds.infrastructure.pets.home.Fennec;
import com.vailor.wilds.infrastructure.pets.home.Gecko;
import com.vailor.wilds.infrastructure.pets.home.GuineaPig;
import com.vailor.wilds.infrastructure.pets.home.Hamster;
import com.vailor.wilds.infrastructure.pets.home.HamsterWheelBlock;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import com.vailor.wilds.infrastructure.pets.home.RedPanda;
import com.vailor.wilds.infrastructure.pets.home.Tortoise;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Red panda, fennec, tortoise, chameleon, gecko, guinea pig and hamster: each one's own trick, its limits, and saving. */
public final class PetHomeTest {
	private static void floor(GameTestHelper helper, Block block) {
		fill(helper, 0, 0, 0, 31, 0, 23, block);
	}

	private static <T extends WildAnimal> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double y, double z) {
		T pet = spawn(helper, type, x, y, z);
		pet.tame(owner);
		return pet;
	}

	private static void use(TestPlayer player, WildAnimal pet, Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.interactOn(pet, InteractionHand.MAIN_HAND, pet.position());
	}

	private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
		T mob = helper.spawn(type, new Vec3(x, y, z));
		mob.setNoAi(true);
		mob.setPersistenceRequired();
		return mob;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void allAreWonByTheirFoodKeepWhatTheyAreAndLiveWhereTheyShould(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		record Kind(EntityType<? extends WildAnimal> type, Item food, int meals, ResourceKey<Biome> home, ResourceKey<Biome> notHome) {
		}
		for (Kind kind : List.of(
				new Kind(HomePets.RED_PANDA, Items.BAMBOO, 4, Biomes.BAMBOO_JUNGLE, Biomes.PLAINS),
				new Kind(HomePets.FENNEC, Items.SWEET_BERRIES, 5, Biomes.DESERT, Biomes.FOREST),
				new Kind(HomePets.TORTOISE, Items.MELON_SLICE, 6, Biomes.SAVANNA, Biomes.TAIGA),
				new Kind(HomePets.CHAMELEON, Items.SPIDER_EYE, 4, Biomes.JUNGLE, Biomes.PLAINS),
				new Kind(HomePets.GECKO, Items.SPIDER_EYE, 4, Biomes.MANGROVE_SWAMP, Biomes.PLAINS),
				new Kind(HomePets.GUINEA_PIG, Items.CARROT, 3, Biomes.WINDSWEPT_HILLS, Biomes.DESERT),
				new Kind(HomePets.HAMSTER, Items.WHEAT_SEEDS, 3, Biomes.SUNFLOWER_PLAINS, Biomes.JUNGLE))) {
			String name = kind.type().getDescriptionId();
			WildAnimal animal = spawn(helper, kind.type(), 11.5, 1, 11.5);
			use(player, animal, Items.STICK);
			check(helper, !animal.isTame() && animal.trust().of(player.getUUID()) == 0, name + " is won with a stick");
			use(player, animal, kind.food());
			check(helper, Math.abs(animal.trust().of(player.getUUID()) - 1.0 / kind.meals()) < 0.001, name + " does not like its food");
			animal.tame(player);
			animal.setVariant(2);
			animal.keeping().order(Order.STAY_HOME);
			WildAnimal loaded = saveAndLoad(helper, animal);
			check(helper, loaded.isOwnedBy(player) && loaded.variant() == 2 && loaded.keeping().order() == Order.STAY_HOME,
					name + " is another after saving");
			check(helper, spawnsIn(helper, kind.type(), MobCategory.CREATURE, kind.home())
					&& !spawnsIn(helper, kind.type(), MobCategory.CREATURE, kind.notHome()), name + " in the wrong place");
			animal.discard();
		}
		player.leave();
		helper.succeed();
	}

	// ---- Red panda ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 700)
	public void theRedPandaStandsUpToAMonsterBehindAWallEvenWhenToldToSit(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		RedPanda panda = pet(helper, HomePets.RED_PANDA, player, 8.5, 1, 11.5);
		panda.keeping().order(Order.SIT);
		fill(helper, 12, 1, 0, 12, 6, 23, Blocks.STONE);
		still(helper, EntityTypes.COW, 9.5, 1, 15.5);
		Mob[] husk = new Mob[1];
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, !panda.isPosing(), "afraid of a cow"))
				.thenExecute(() -> husk[0] = still(helper, EntityTypes.HUSK, 16.5, 1, 11.5))
				.thenWaitUntil(() -> check(helper, panda.isPosing(), "does not sense it"))
				.thenIdle(30)
				.thenExecute(() -> {
					Vec3 towards = husk[0].position().subtract(panda.position()).normalize();
					check(helper, Vec3.directionFromRotation(0, panda.yBodyRot).dot(towards) > 0.9, "shows its paws to nobody");
					check(helper, panda.isOrderedToSit() && husk[0].getHealth() == husk[0].getMaxHealth(), "it only warns");
					husk[0].discard();
				})
				.thenWaitUntil(() -> check(helper, !panda.isPosing(), "still excited"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Fennec ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1200)
	public void theFennecPointsAtWhatMovesUndergroundAndAtNothingElse(GameTestHelper helper) {
		// A tunnel under solid ground. The far half holds ore and somebody who stands still.
		fill(helper, 0, 0, 0, 31, 4, 23, Blocks.SANDSTONE);
		fill(helper, 10, 1, 11, 14, 2, 12, Blocks.AIR);
		fill(helper, 10, 1, 14, 14, 2, 16, Blocks.DIAMOND_ORE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 5, 6.5);
		Fennec fennec = pet(helper, HomePets.FENNEC, player, 8.5, 5, 8.5);
		fennec.keeping().order(Order.SIT);
		Mob quiet = still(helper, EntityTypes.HUSK, 11.5, 1, 12);
		still(helper, EntityTypes.COW, 9.5, 5, 9.5);
		Mob[] walker = new Mob[1];
		helper.startSequence()
				.thenExecuteFor(300, () -> check(helper, fennec.heard() == null && !fennec.isPosing(), "hears ore or statues"))
				.thenExecute(() -> {
					quiet.discard();
					walker[0] = still(helper, EntityTypes.HUSK, 10.7, 1, 12);
					walker[0].setNoAi(true);
				})
				.thenWaitUntil(() -> {
					// Paces up and down.
					double x = 12 + Math.sin(helper.getTick() * 0.08) * 1.2;
					Vec3 at = helper.absoluteVec(new Vec3(x, 1, 12));
					walker[0].setPos(at);
					check(helper, fennec.heard() == walker[0] && fennec.isPosing(), "deaf");
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, fennec.getXRot() > 15, "does not point down: " + fennec.getXRot());
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Tortoise ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void theTortoiseHidesInItsShellWhichHoldsMostBlows(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		Tortoise open = spawn(helper, HomePets.TORTOISE, 24.5, 1, 11.5);
		open.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 5);
		Tortoise tortoise = spawn(helper, HomePets.TORTOISE, 8.5, 1, 11.5);
		Mob husk = still(helper, EntityTypes.HUSK, 11.5, 1, 11.5);
		Vec3[] at = new Vec3[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tortoise.isPosing(), "not afraid"))
				.thenExecute(() -> {
					at[0] = tortoise.position();
					tortoise.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 10);
					check(helper, tortoise.getHealth() > tortoise.getMaxHealth() - 3, "the shell is no use: " + tortoise.getHealth());
				})
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, tortoise.isPosing() && tortoise.position().distanceTo(at[0]) < 1, "walks in its shell");
					husk.discard();
				})
				.thenWaitUntil(() -> check(helper, !tortoise.isPosing(), "never comes out"))
				.thenSucceed();
	}

	/** The helper's own way also covers the padding, which is more than the game allows at once. */
	private static void climate(GameTestHelper helper, ResourceKey<Biome> biome) {
		check(helper, FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(31, 7, 23)),
				helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome)).left().isPresent(), "no biome for the test");
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void theTortoiseDigsInForTheColdAndAMealOrAFireWakesIt(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		ResourceKey<Biome> before = helper.getLevel().getBiome(helper.absolutePos(new BlockPos(8, 1, 11))).unwrapKey().orElseThrow();
		climate(helper, Biomes.SNOWY_PLAINS);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Tortoise tortoise = pet(helper, HomePets.TORTOISE, player, 8.5, 1, 11.5);
		Tortoise warm = pet(helper, HomePets.TORTOISE, player, 26.5, 1, 11.5);
		warm.keeping().order(Order.SIT);
		helper.setBlock(new BlockPos(27, 1, 11), Blocks.CAMPFIRE);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tortoise.isDugIn(), "freezes"))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, !warm.isDugIn(), "sleeps by the fire");
					check(helper, tortoise.getHealth() == tortoise.getMaxHealth() && saveAndLoad(helper, tortoise).isDugIn(), "the cold hurt it");
					use(player, tortoise, Items.MELON_SLICE);
					check(helper, !tortoise.isDugIn() && player.getMainHandItem().isEmpty(), "sleeps through its meal");
				})
				.thenExecuteFor(200, () -> check(helper, !tortoise.isDugIn(), "asleep again at once"))
				.thenExecute(() -> {
					climate(helper, before);
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void theTortoiseCarriesItsOwnerAtItsOwnSpeed(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 14.5, 1, 13.5);
		Tortoise tortoise = pet(helper, HomePets.TORTOISE, player, 15.5, 1, 11.5);
		Vec3 start = tortoise.position();
		use(stranger, tortoise, Items.AIR);
		check(helper, !tortoise.isVehicle(), "carries strangers");
		stranger.leave();
		use(player, tortoise, Items.AIR);
		check(helper, tortoise.hasPassenger(player) && tortoise.keeping().order() == Order.FOLLOW, "cannot be ridden");
		Vec3[] last = {start};
		helper.startSequence()
				.thenExecuteFor(400, () -> {
					double step = tortoise.position().subtract(last[0]).horizontalDistance();
					check(helper, step < 0.12, "gallops: " + step);
					last[0] = tortoise.position();
				})
				.thenWaitUntil(() -> check(helper, tortoise.position().distanceTo(start) > 1, "does not move"))
				.thenExecute(() -> {
					check(helper, tortoise.hasPassenger(player), "threw its owner off");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Chameleon ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void theChameleonTakesTheColourOfItsPlaceAndOfItsOwnersShirt(GameTestHelper helper) {
		floor(helper, Blocks.WOOL.pick(DyeColor.CYAN));
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Chameleon chameleon = pet(helper, HomePets.CHAMELEON, player, 8.5, 1, 11.5);
		chameleon.keeping().order(Order.SIT);
		int cyan = Tint.within(Blocks.WOOL.pick(DyeColor.CYAN).defaultMapColor().col);
		int red = Tint.within(0xC02020);
		check(helper, chameleon.variant() != cyan, "it is born that colour");
		helper.startSequence()
				.thenIdle(8)
				.thenExecute(() -> check(helper, chameleon.variant() != cyan, "changes at once"))
				.thenWaitUntil(() -> check(helper, chameleon.variant() == cyan, "stays as it is"))
				.thenExecute(() -> {
					ItemStack shirt = new ItemStack(Items.LEATHER_CHESTPLATE);
					shirt.set(DataComponents.DYED_COLOR, new DyedItemColor(0xC02020));
					player.setItemSlot(EquipmentSlot.CHEST, shirt);
					chameleon.keeping().order(Order.FOLLOW);
					check(helper, chameleon.climbOnto(player), "does not climb up");
				})
				.thenWaitUntil(() -> check(helper, player.getShoulderEntityLeft().getIntOr("Variant", 0) == red, "ignores the shirt"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Gecko ----

	/** A small house of stone with a roof at height 5. */
	private static void house(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		fill(helper, 6, 1, 6, 14, 5, 14, Blocks.STONE);
		fill(helper, 7, 1, 7, 13, 4, 13, Blocks.AIR);
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 7000)
	public void theGeckoRunsUpTheWallAndOverTheCeilingAndComesDownUnhurt(GameTestHelper helper) {
		house(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 10.5);
		Gecko gecko = pet(helper, HomePets.GECKO, player, 9.5, 1, 9.5);
		boolean[] wall = new boolean[1];
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (gecko.clingsTo().getAxis() != Direction.Axis.Y) {
						wall[0] = true;
						BlockPos behind = gecko.blockPosition().relative(gecko.clingsTo());
						check(helper, helper.getLevel().getBlockState(behind).is(Blocks.STONE), "clings to the air");
					}
					check(helper, !gecko.isInWall(), "crawls through the stone");
					check(helper, gecko.clingsTo() == Direction.UP, "stays below");
				})
				.thenExecute(() -> {
					check(helper, wall[0], "got up there without a wall");
					check(helper, gecko.getY() > helper.absoluteVec(new Vec3(0, 4, 0)).y, "a low ceiling");
					gecko.keeping().order(Order.SIT);
				})
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, gecko.onGround() && gecko.clingsTo() == Direction.DOWN, "sits in the air");
					check(helper, gecko.getHealth() == gecko.getMaxHealth(), "hurt itself");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void theGeckoCatchesInsectsAndLeavesNamedOnesAndOtherAnimals(GameTestHelper helper) {
		house(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 10.5);
		Gecko gecko = pet(helper, HomePets.GECKO, player, 9.5, 1, 9.5);
		LivingEntity named = still(helper, EntityTypes.SILVERFISH, 8.5, 1, 12.5);
		named.setCustomName(Component.literal("Sylvia"));
		LivingEntity rabbit = still(helper, EntityTypes.RABBIT, 12.5, 1, 8.5);
		LivingEntity pest = still(helper, EntityTypes.SILVERFISH, 12.5, 1, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !pest.isAlive(), "tolerates insects"))
				.thenIdle(200)
				.thenExecute(() -> {
					check(helper, named.isAlive() && named.getHealth() == named.getMaxHealth()
							&& rabbit.getHealth() == rabbit.getMaxHealth(), "bites friends");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest
	public void aGeckoLiesFlatAgainstEverySide(GameTestHelper helper) {
		for (Direction on : Direction.values()) {
			for (Direction looks : Direction.values()) {
				if (on.getAxis() == looks.getAxis()) {
					continue;
				}
				Vector3f nose = Gecko.attitude(on, looks).transform(new Vector3f(0, 0, -1));
				Vector3f feet = Gecko.attitude(on, looks).transform(new Vector3f(0, -1, 0));
				check(helper, nose.distance(looks.getStepX(), looks.getStepY(), looks.getStepZ()) < 0.01
						&& feet.distance(on.getStepX(), on.getStepY(), on.getStepZ()) < 0.01, "crooked on " + on + " towards " + looks);
			}
		}
		helper.succeed();
	}

	// ---- Guinea pig and hamster ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void guineaPigsBegForTheirFoodOnlyAndAreHappyTogether(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		GuineaPig one = pet(helper, HomePets.GUINEA_PIG, player, 12.5, 1, 11.5);
		GuineaPig other = pet(helper, HomePets.GUINEA_PIG, player, 13.5, 1, 11.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		helper.startSequence()
				.thenExecuteFor(150, () -> check(helper, !one.isPosing() && !other.isPosing(), "begs for bread"))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT)))
				.thenWaitUntil(() -> check(helper, one.isPosing() || other.isPosing(), "is not interested in carrots"))
				.thenWaitUntil(() -> check(helper, one.keeping().isCheerful() && other.keeping().isCheerful(), "bored of each other"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1800)
	public void fourGuineaPigsShareAHutchAndTheFifthDoesNotFit(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		BlockPos hutch = new BlockPos(11, 1, 11);
		helper.setBlock(hutch, PetGoods.PET_HUTCH);
		helper.setBlock(new BlockPos(11, 1, 15), PetGoods.PET_BED);
		GuineaPig[] pigs = new GuineaPig[5];
		for (int i = 0; i < 5; i++) {
			pigs[i] = pet(helper, HomePets.GUINEA_PIG, player, 13.5, 1, 9.5 + i);
			pigs[i].keeping().order(Order.STAY_HOME);
		}
		check(helper, pigs[4].keeping().bed() == null, "crowded, or in a dog's bed");
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (int i = 0; i < 4; i++) {
						check(helper, pigs[i].isResting() && pigs[i].position().distanceTo(
								Vec3.atBottomCenterOf(helper.absolutePos(hutch))) < 0.8, i + " is not in bed");
					}
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), lying -> lying.getItem().is(item)).stream()
				.mapToInt(lying -> lying.getItem().getCount()).sum();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 2400)
	public void theHamsterHidesSeedsAndEveryOneOfThemComesBack(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Hamster hamster = pet(helper, HomePets.HAMSTER, player, 12.5, 1, 11.5);
		helper.spawnItem(Items.WHEAT_SEEDS, new Vec3(14.5, 1, 13.5)).setItem(new ItemStack(Items.WHEAT_SEEDS, 40));
		helper.spawnItem(Items.DIAMOND, new Vec3(14.5, 1, 9.5));
		Consumer<String> count = when -> check(helper, lying(helper, Items.WHEAT_SEEDS) + hamster.stored(Items.WHEAT_SEEDS)
				+ (hamster.cheeks().is(Items.WHEAT_SEEDS) ? hamster.cheeks().getCount() : 0) == 40, "seeds appear or vanish " + when);
		helper.startSequence()
				.thenWaitUntil(() -> {
					count.accept("on the way");
					check(helper, hamster.isStuffed() && hamster.cheeks().getCount() <= Hamster.CHEEKFUL, "leaves them");
				})
				.thenExecute(() -> check(helper, saveAndLoad(helper, hamster).cheeks().getCount() == hamster.cheeks().getCount(), "lost on saving"))
				.thenWaitUntil(() -> {
					count.accept("on the way");
					check(helper, hamster.stored(Items.WHEAT_SEEDS) == 40, "does not hide them all");
				})
				.thenExecute(() -> {
					check(helper, saveAndLoad(helper, hamster).stored(Items.WHEAT_SEEDS) == 40, "the store is not saved");
					check(helper, lying(helper, Items.DIAMOND) == 1, "takes more than seeds");
					player.sneak(true);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					player.teleportTo(hamster.getX() + 1, hamster.getY(), hamster.getZ());
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					player.interactOn(hamster, InteractionHand.MAIN_HAND, hamster.position());
					check(helper, hamster.stored(Items.WHEAT_SEEDS) == 0
							&& lying(helper, Items.WHEAT_SEEDS) + player.getInventory().countItem(Items.WHEAT_SEEDS) == 40, "keeps some");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 2400)
	public void theHamsterRunsInItsWheelAndTheWheelStopsWithoutIt(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		BlockPos wheel = new BlockPos(14, 1, 11);
		helper.setBlock(wheel, PetGoods.HAMSTER_WHEEL);
		Hamster hamster = pet(helper, HomePets.HAMSTER, player, 12.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getBlockState(wheel).getValue(HamsterWheelBlock.TURNING) && hamster.isInWheel(), "no fun"))
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(wheel).getValue(HamsterWheelBlock.TURNING), "gives up at once");
					hamster.discard();
				})
				.thenIdle(45)
				.thenExecute(() -> {
					check(helper, !helper.getBlockState(wheel).getValue(HamsterWheelBlock.TURNING), "turns by itself");
					player.leave();
				})
				.thenSucceed();
	}
}
