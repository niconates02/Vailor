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

import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Ferret;
import com.vailor.wilds.infrastructure.pets.Hedgehog;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The ferret, which borrows, and the hedgehog, which bristles. */
public final class PetSmallTest {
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

	/** Held, carried by the ferret and lying about, all together. */
	private static int everywhere(GameTestHelper helper, TestPlayer player, Ferret ferret, Item item) {
		return player.getInventory().countItem(item) + (ferret.carried().is(item) ? ferret.carried().getCount() : 0)
				+ helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), lying -> lying.getItem().is(item)).stream()
						.mapToInt(lying -> lying.getItem().getCount()).sum();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void bothAreWonByFeedingAndLiveWhereTheyShould(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Ferret ferret = spawn(helper, PetAnimals.FERRET, 11.5, 1, 11.5);
		use(player, ferret, Items.EGG);
		use(player, ferret, Items.EGG);
		use(player, ferret, Items.EGG);
		check(helper, !ferret.isTame() && player.getMainHandItem().is(Items.EGG), "two meals a day are enough");
		check(helper, ferret.trust().of(player.getUUID()) == 0.5, "forgot a meal");
		Hedgehog hedgehog = spawn(helper, PetAnimals.HEDGEHOG, 12.5, 1, 11.5);
		use(player, hedgehog, Items.APPLE);
		check(helper, hedgehog.trust().of(player.getUUID()) == 0.25, "does not like apples");
		check(helper, spawnsIn(helper, PetAnimals.FERRET, MobCategory.CREATURE, Biomes.MEADOW)
				&& !spawnsIn(helper, PetAnimals.FERRET, MobCategory.CREATURE, Biomes.DESERT), "ferrets in the wrong place");
		check(helper, spawnsIn(helper, PetAnimals.HEDGEHOG, MobCategory.CREATURE, Biomes.FOREST)
				&& !spawnsIn(helper, PetAnimals.HEDGEHOG, MobCategory.CREATURE, Biomes.JUNGLE), "hedgehogs in the wrong place");
		player.leave();
		helper.succeed();
	}

	// ---- Ferret ----

	/** One block high and six long, open towards the owner and closed at the far end. */
	private static void tunnel(GameTestHelper helper) {
		fill(helper, 16, 1, 9, 22, 2, 13, Blocks.STONE);
		fill(helper, 16, 1, 11, 21, 1, 11, Blocks.AIR);
	}

	/** Nearest to the thing is the outside of the wall, and there it used to stay. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void theFerretFindsTheHoleFromBehindTheHill(GameTestHelper helper) {
		lawn(helper);
		tunnel(helper);
		fill(helper, 9, 1, 0, 9, 2, 23, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		Ferret ferret = pet(helper, PetAnimals.FERRET, player, 20.5, 14.5);
		Vec3 deep = helper.absoluteVec(new Vec3(20.5, 1, 11.5));
		ItemEntity lost = new ItemEntity(helper.getLevel(), deep.x, deep.y, deep.z, new ItemStack(Items.DIAMOND, 3), 0, 0, 0);
		helper.getLevel().addFreshEntity(lost);
		// Until the thing has lain long enough, so that it really starts from there.
		helper.onEachTick(() -> {
			if (lost.tickCount < 40) {
				ferret.getNavigation().stop();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.DIAMOND) == 3, "It is at " + helper.relativeVec(ferret.position())))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void theFerretFetchesOutOfAHoleOneBlockHigh(GameTestHelper helper) {
		lawn(helper);
		tunnel(helper);
		// Behind its owner it could stroll so far from the hole that it no longer sees what lies there.
		fill(helper, 9, 1, 0, 9, 2, 23, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		pet(helper, PetAnimals.FERRET, player, 12.5, 11.5);
		Vec3 deep = helper.absoluteVec(new Vec3(20.5, 1, 11.5));
		ItemEntity lost = new ItemEntity(helper.getLevel(), deep.x, deep.y, deep.z, new ItemStack(Items.DIAMOND, 3), 0, 0, 0);
		helper.getLevel().addFreshEntity(lost);
		Vec3 open = helper.absoluteVec(new Vec3(11.5, 1, 18.5));
		ItemEntity easy = new ItemEntity(helper.getLevel(), open.x, open.y, open.z, new ItemStack(Items.STICK), 0, 0, 0);
		helper.getLevel().addFreshEntity(easy);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.DIAMOND) == 3, "did not bring them"))
				.thenExecute(() -> {
					check(helper, easy.isAlive(), "it is not a dog: what lies in the open its owner can fetch");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void theFerretBorrowsOneAndGivesItBackWhenPlayedWith(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		player.getInventory().setItem(3, new ItemStack(Items.EMERALD, 5));
		ItemStack keepsake = new ItemStack(Items.DIAMOND);
		keepsake.set(DataComponents.CUSTOM_NAME, Component.literal("Ring"));
		player.getInventory().setItem(2, keepsake);
		player.getInventory().setItem(4, new ItemStack(Items.IRON_PICKAXE));
		Ferret ferret = pet(helper, PetAnimals.FERRET, player, 13.5, 11.5);
		check(helper, !ferret.hasBorrowed(), "already?");
		ferret.feelLikeMischief();
		helper.onEachTick(() -> check(helper, everywhere(helper, player, ferret, Items.EMERALD) == 5
				&& everywhere(helper, player, ferret, Items.DIAMOND) == 1, "something got lost"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ferret.hasBorrowed(), "resists temptation"))
				.thenExecute(() -> {
					check(helper, ferret.carried().is(Items.EMERALD) && ferret.carried().getCount() == 1, "took more than one");
					Ferret loaded = saveAndLoad(helper, ferret);
					check(helper, loaded.hasBorrowed() && loaded.carried().is(Items.EMERALD), "lost on saving");
				})
				.thenWaitUntil(() -> check(helper, ferret.isPosing(), "does not dance with it"))
				.thenIdle(200)
				.thenExecute(() -> {
					check(helper, ferret.hasBorrowed() && ferret.distanceTo(player) < 14, "should tease, not run away");
					use(player, ferret, Items.AIR);
					check(helper, player.getInventory().countItem(Items.EMERALD) == 5 && !ferret.isCarrying(), "did not give it back");
					check(helper, ferret.keeping().isCheerful(), "playing is fun");
				})
				.thenIdle(200)
				.thenExecute(() -> {
					check(helper, !ferret.isCarrying(), "stole again at once");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void theFerretDoesNotStealAgainWhenPlayedWithAtOnce(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		player.getInventory().setItem(3, new ItemStack(Items.EMERALD, 5));
		Ferret ferret = pet(helper, PetAnimals.FERRET, player, 13.5, 11.5);
		// Goals are looked over every other tick only, so play with it once on each of the two.
		GameTestSequence sequence = helper.startSequence();
		for (int half = 0; half < 2; half++) {
			int turn = half;
			sequence.thenExecute(ferret::feelLikeMischief)
					.thenWaitUntil(() -> check(helper, ferret.hasBorrowed() && (ferret.tickCount + ferret.getId()) % 2 == turn,
							"resists temptation"))
					.thenExecute(() -> use(player, ferret, Items.AIR))
					.thenExecuteFor(100, () -> check(helper, !ferret.isCarrying(), "stole again at once"));
		}
		sequence.thenExecute(player::leave).thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3200)
	public void theFerretBringsItBackEvenIfNobodyPlays(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		player.getInventory().setItem(5, new ItemStack(Items.GOLD_NUGGET));
		Ferret ferret = pet(helper, PetAnimals.FERRET, player, 13.5, 11.5);
		ferret.feelLikeMischief();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ferret.hasBorrowed(), "resists temptation"))
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.GOLD_NUGGET) == 1, "keeps it for ever"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Hedgehog ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900)
	public void theHedgehogEatsGardenPestsOnly(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		pet(helper, PetAnimals.HEDGEHOG, player, 11.5, 11.5);
		LivingEntity snail = helper.spawnWithNoFreeWill(DesertAnimals.SNAIL, new BlockPos(16, 1, 11));
		LivingEntity pet = helper.spawnWithNoFreeWill(DesertAnimals.SNAIL, new BlockPos(13, 1, 13));
		pet.setCustomName(Component.literal("Turbo"));
		LivingEntity beetle = helper.spawnWithNoFreeWill(DesertAnimals.BEETLE, new BlockPos(14, 1, 10));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !snail.isAlive(), "leaves the snail to the lettuce"))
				.thenIdle(100)
				.thenExecute(() -> {
					check(helper, pet.isAlive(), "ate a snail with a name");
					check(helper, beetle.isAlive(), "beetles are good for a garden");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 600)
	public void theHedgehogCurlsUpBeforeAMonsterAndUnrollsAfterwards(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 11.5);
		Hedgehog hedgehog = pet(helper, PetAnimals.HEDGEHOG, player, 11.5, 11.5);
		hedgehog.setOrderedToSit(true);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> check(helper, !hedgehog.isCurled(), "afraid of nothing"))
				.thenExecute(() -> {
					Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(14, 1, 11));
					zombie.setPersistenceRequired();
				})
				.thenWaitUntil(() -> check(helper, hedgehog.isCurled(), "not afraid of a husk"))
				.thenExecute(() -> {
					Mob husk = helper.getLevel().getEntitiesOfClass(Mob.class, helper.getBounds(), mob -> mob.getType() == EntityTypes.HUSK).getFirst();
					float before = hedgehog.getHealth();
					husk.doHurtTarget(helper.getLevel(), hedgehog);
					check(helper, hedgehog.isAlive() && before - hedgehog.getHealth() < 2, "the spines did not help");
					check(helper, husk.getHealth() < husk.getMaxHealth(), "biting it should hurt");
					husk.discard();
				})
				.thenWaitUntil(() -> check(helper, !hedgehog.isCurled(), "stays curled up"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 200)
	public void aBareHandIsPricked(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Hedgehog hedgehog = spawn(helper, PetAnimals.HEDGEHOG, 11.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, hedgehog.isCurled(), "a stranger standing over it should frighten it"))
				.thenIdle(5)
				.thenExecute(() -> {
					float before = player.getHealth();
					player.attack(hedgehog);
					check(helper, player.getHealth() < before, "not pricked");
					player.leave();
				})
				.thenSucceed();
	}
}
