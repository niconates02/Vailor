package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.jungle.Monkey;
import com.vailor.wilds.infrastructure.kit.Keeping;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.PetGoods;
import com.vailor.wilds.infrastructure.pets.Shoulders;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What every pet of the mod shares: orders, a bed, a collar, a mood, and young that belong to the family. */
public final class PetKeepingTest {
	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static <T extends WildAnimal> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double z) {
		T pet = spawn(helper, type, x, 1, z);
		pet.tame(owner);
		return pet;
	}

	private static void use(TestPlayer player, WildAnimal pet, Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.interactOn(pet, InteractionHand.MAIN_HAND, pet.position());
	}

	private static List<EntityType<? extends WildAnimal>> everyPet() {
		return List.of(JungleAnimals.MONKEY, JungleAnimals.MACAW, JungleAnimals.TOUCAN, ForestAnimals.RACCOON,
				ForestAnimals.OWL, RiverAnimals.OTTER, RiverAnimals.CAPYBARA, DesertAnimals.ROADRUNNER);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void everyPetTakesOrdersAndWearsACollar(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 12.5, 1, 11.5);
		for (EntityType<? extends WildAnimal> type : everyPet()) {
			String name = EntityType.getKey(type).getPath();
			WildAnimal wild = spawn(helper, type, 11.5, 1, 11.5);
			check(helper, wild.isPet() && wild.collar() == null, name + " should be a pet, and bare in the wild");
			WildAnimal pet = wild;
			pet.tame(player);
			check(helper, pet.collar() == DyeColor.RED, name + " got no collar");
			for (Order order : List.of(Order.SIT, Order.STAY_HOME, Order.FOLLOW)) {
				use(stranger, pet, Items.AIR);
				use(player, pet, Items.AIR);
				check(helper, pet.keeping().order() == order, name + " should " + order + ", does " + pet.keeping().order());
				check(helper, pet.comesAlong() == (order == Order.FOLLOW), name + " follows at the wrong time");
			}
			use(stranger, pet, Items.DYE.pick(DyeColor.BLUE));
			check(helper, pet.collar() == DyeColor.RED, name + " was dyed by a stranger");
			use(player, pet, Items.DYE.pick(DyeColor.BLUE));
			check(helper, pet.collar() == DyeColor.BLUE && player.getMainHandItem().isEmpty(), name + " was not dyed");
			check(helper, saveAndLoad(helper, pet).collar() == DyeColor.BLUE, name + " lost its colour");
			use(player, pet, Items.SHEARS);
			check(helper, pet.collar() == null, name + " kept its collar");
			check(helper, saveAndLoad(helper, pet).collar() == null, name + " found a collar");
			pet.discard();
		}
		player.leave();
		stranger.leave();
		helper.succeed();
	}

	/** A mount keeps to sitting and standing, as before. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void mountsAreNotPets(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		WildAnimal moose = pet(helper, ForestAnimals.MOOSE, player, 12.5, 11.5);
		check(helper, !moose.isPet() && moose.collar() == null, "a moose is no lap dog");
		use(player, moose, Items.AIR);
		check(helper, moose.isOrderedToSit(), "did not sit");
		use(player, moose, Items.AIR);
		check(helper, !moose.isOrderedToSit() && moose.keeping().order() == Order.FOLLOW, "did not get up");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 700)
	public void onlyTheOneToldToStaysHome(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 29.5, 1, 11.5);
		WildAnimal stays = pet(helper, ForestAnimals.RACCOON, player, 4.5, 8.5);
		WildAnimal comes = pet(helper, ForestAnimals.RACCOON, player, 4.5, 14.5);
		stays.keeping().order(Order.STAY_HOME);
		BlockPos home = stays.blockPosition();
		helper.onEachTick(() -> check(helper, home.closerToCenterThan(stays.position(), Keeping.HOME_RANGE + 2), "left home"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, comes.distanceTo(player) < 6, "did not follow"))
				.thenIdle(300)
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void petsSleepInBedsOfTheirOwn(GameTestHelper helper) {
		lawn(helper);
		// The first is nearer to both.
		BlockPos[] beds = {new BlockPos(9, 1, 11), new BlockPos(6, 1, 15)};
		for (BlockPos bed : beds) {
			helper.setBlock(bed, PetGoods.PET_BED);
		}
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		// One was told to stay, the other sleeps because its owner is at home.
		WildAnimal stays = pet(helper, JungleAnimals.MONKEY, player, 16.5, 11.5);
		WildAnimal follows = pet(helper, JungleAnimals.MACAW, player, 15.5, 10.5);
		stays.keeping().order(Order.STAY_HOME);
		check(helper, stays.keeping().bed() != null, "knows no bed");
		// After its bed is gone it may doze off again on the ground, so waking up counts once.
		boolean[] disturbed = {false, false};
		helper.onEachTick(() -> disturbed[1] |= disturbed[0] && !stays.isResting());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, stays.isResting() && follows.isResting(), "not asleep: " + stays.isResting() + ", " + follows.isResting()))
				.thenExecute(() -> {
					check(helper, !stays.keeping().bed().equals(follows.keeping().bed()), "two pets in one bed");
					for (WildAnimal pet : List.of(stays, follows)) {
						check(helper, pet.blockPosition().equals(pet.keeping().bed()), "sleeps beside its bed");
						WildAnimal loaded = saveAndLoad(helper, pet);
						check(helper, pet.keeping().bed().equals(loaded.keeping().bed())
								&& loaded.keeping().order() == pet.keeping().order(), "forgot its bed or its orders");
					}
				})
				.thenIdle(220)
				.thenExecute(() -> {
					helper.getLevel().removeBlock(stays.keeping().bed(), false);
					var away = helper.absoluteVec(new net.minecraft.world.phys.Vec3(30.5, 1, 11.5));
					player.teleportTo(away.x, away.y, away.z);
					disturbed[0] = true;
				})
				.thenWaitUntil(() -> check(helper, disturbed[1], "sleeps on without a bed"))
				.thenWaitUntil(() -> check(helper, !follows.isResting() && follows.distanceTo(player) < 6,
						"should wake up and follow: resting " + follows.isResting() + ", " + follows.distanceTo(player) + " away"))
				.thenExecute(() -> {
					check(helper, stays.keeping().isCheerful() && follows.keeping().isCheerful(), "slept badly");
					check(helper, stays.keeping().order() == Order.STAY_HOME, "forgot to stay when its bed was broken");
					player.leave();
				})
				.thenSucceed();
	}

	private static final List<EntityType<? extends WildAnimal>> OF_THE_HOUSE = List.of(HomePets.RED_PANDA, HomePets.FENNEC, HomePets.TORTOISE,
			HomePets.CHAMELEON, HomePets.GECKO, HomePets.GUINEA_PIG, HomePets.HAMSTER, PetAnimals.HEDGEHOG);
	private static final List<EntityType<? extends WildAnimal>> OF_THE_YARD = List.of(PetAnimals.SHEEPDOG, PetAnimals.HOUND, PetAnimals.TERRIER,
			PetAnimals.MOUNTAIN_DOG, PetAnimals.FERRET, RiverAnimals.CAPYBARA, RiverAnimals.OTTER);
	private static final List<EntityType<? extends WildAnimal>> OF_THE_WILD = List.of(JungleAnimals.MONKEY, JungleAnimals.MACAW, JungleAnimals.TOUCAN,
			ForestAnimals.RACCOON, ForestAnimals.OWL, DesertAnimals.ROADRUNNER);

	/** They settle within 0.12, but one that is awake and strolls past may push a sleeper a little, until it slides back. The rim begins further out. */
	private static final double IN_THE_HOLLOW = 0.3;

	/** Each has a bed three blocks before it. A minute later whoever sleeps at this hour lies in the hollow of it, and stays there. */
	private static void sleepInTheMiddle(GameTestHelper helper, List<EntityType<? extends WildAnimal>> kinds) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 4.5);
		List<WildAnimal> pets = new ArrayList<>();
		for (int i = 0; i < kinds.size(); i++) {
			boolean cavy = kinds.get(i) == HomePets.GUINEA_PIG || kinds.get(i) == HomePets.HAMSTER;
			helper.setBlock(new BlockPos(4 + 3 * i, 1, 13), cavy ? PetGoods.PET_HUTCH : PetGoods.PET_BED);
			WildAnimal pet = pet(helper, kinds.get(i), player, 4.5 + 3 * i, 10.5);
			pet.keeping().order(Order.STAY_HOME);
			pets.add(pet);
		}
		List<WildAnimal> sleepers = pets.stream().filter(pet -> !pet.isActiveNow()).toList();
		check(helper, !sleepers.isEmpty(), "nobody is tired");
		check(helper, pets.stream().map(pet -> pet.keeping().bed()).distinct().count() == pets.size(), "two pets in one bed");
		Runnable allAsleep = () -> {
			StringBuilder wrong = new StringBuilder();
			for (WildAnimal pet : sleepers) {
				Vec3 off = pet.position().subtract(Vec3.atBottomCenterOf(pet.keeping().bed()));
				if (!pet.isResting() || off.horizontalDistance() > IN_THE_HOLLOW || off.y > 0.3) {
					wrong.append(EntityType.getKey(pet.getType()).getPath()).append(pet.isResting() ? " asleep " : " awake ").append(off).append("; ");
				}
			}
			check(helper, wrong.isEmpty(), "not in the middle of its bed: " + wrong);
		};
		helper.startSequence()
				.thenWaitUntil(allAsleep)
				.thenExecute(() -> check(helper, helper.getTick() <= 1200, "took " + helper.getTick() + " ticks"))
				.thenExecuteFor(200, allAsleep)
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1450)
	public void petsOfTheHouseSleepInTheMiddleOfTheirBedsByNight(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_HOUSE);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1450)
	public void petsOfTheHouseSleepInTheMiddleOfTheirBedsByDay(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_HOUSE);
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1450)
	public void petsOfTheYardSleepInTheMiddleOfTheirBedsByNight(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_YARD);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1450)
	public void petsOfTheYardSleepInTheMiddleOfTheirBedsByDay(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_YARD);
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1450)
	public void petsOfTheWildSleepInTheMiddleOfTheirBedsByNight(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_WILD);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1450)
	public void petsOfTheWildSleepInTheMiddleOfTheirBedsByDay(GameTestHelper helper) {
		sleepInTheMiddle(helper, OF_THE_WILD);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void sentToBedByDayItGoesThereAndGetsUp(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(new BlockPos(8, 1, 11), PetGoods.PET_BED);
		TestPlayer player = TestPlayer.join(helper, 17.5, 1, 11.5);
		WildAnimal monkey = pet(helper, JungleAnimals.MONKEY, player, 16.5, 11.5);
		monkey.keeping().order(Order.STAY_HOME);
		BlockPos bed = helper.absolutePos(new BlockPos(8, 1, 11));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, monkey.blockPosition().equals(bed), "did not go to its bed"))
				.thenWaitUntil(() -> check(helper, !monkey.isResting() && !monkey.blockPosition().equals(bed), "stays in bed all day"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void aTreatOrAPatCheersItUp(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		WildAnimal capybara = pet(helper, RiverAnimals.CAPYBARA, player, 11.5, 11.5);
		WildAnimal plain = saveAndLoad(helper, capybara);
		check(helper, plain.keeping().isCheerful(), "a new friend should be happy, also after loading");
		WildAnimal wild = spawn(helper, RiverAnimals.CAPYBARA, 14.5, 1, 11.5);
		check(helper, !wild.keeping().isCheerful(), "a wild one shows its mood to nobody");
		wild.setTame(true, false);
		wild.setOwner(player);
		player.sneak(true);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					use(player, wild, Items.AIR);
					check(helper, wild.keeping().isCheerful() && wild.keeping().order() == Order.FOLLOW, "a pat is not an order");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void youngOfPetsBelongToTheFamily(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		WildAnimal mother = pet(helper, ForestAnimals.RACCOON, player, 11.5, 11.5);
		WildAnimal father = pet(helper, ForestAnimals.RACCOON, player, 12.5, 11.5);
		WildAnimal young = (WildAnimal) mother.getBreedOffspring(helper.getLevel(), father);
		check(helper, young.isTame() && young.isOwnedBy(player), "born wild");
		WildAnimal wild = spawn(helper, ForestAnimals.RACCOON, 13.5, 1, 11.5);
		check(helper, !((WildAnimal) wild.getBreedOffspring(helper.getLevel(), wild)).isTame(), "born tame to wild parents");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void aShoulderShowsTheCollarAndEndsTheOldOrder(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Monkey monkey = pet(helper, JungleAnimals.MONKEY, player, 11.5, 11.5);
		monkey.setCollar(DyeColor.LIME);
		monkey.keeping().order(Order.STAY_HOME);
		player.sneak(true);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					use(player, monkey, Items.AIR);
					player.sneak(false);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					Shoulders.Riders riders = player.getAttached(Shoulders.RIDERS);
					check(helper, riders != null && riders.left().orElseThrow().collar().orElseThrow() == DyeColor.LIME, "no collar up there");
					check(helper, !player.getShoulderEntityLeft().contains("PetHome"), "still thinks of home");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART)
	public void aBedCanBeDyed(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		BlockPos bed = new BlockPos(11, 1, 11);
		helper.setBlock(bed, PetGoods.PET_BED);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(DyeColor.LIME)));
		helper.useBlock(bed, player);
		check(helper, helper.getBlockState(bed).getValue(com.vailor.wilds.infrastructure.pets.PetBedBlock.COLOUR) == DyeColor.LIME, "not dyed");
		player.leave();
		helper.succeed();
	}
}
