package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.domain.pets.Training;
import com.vailor.wilds.domain.pets.Trick;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The seven later breeds with a talent each, and the tricks and games of every dog. */
public final class NewDogsTest {
	private static final List<EntityType<? extends Dog>> NEW = List.of(PetAnimals.DOBERMAN, PetAnimals.POMERANIAN, PetAnimals.STABYHOUN,
			PetAnimals.HUSKY, PetAnimals.CORGI, PetAnimals.DACHSHUND, PetAnimals.GREYHOUND);
	private static final List<EntityType<? extends Dog>> OLD =
			List.of(PetAnimals.SHEEPDOG, PetAnimals.HOUND, PetAnimals.TERRIER, PetAnimals.MOUNTAIN_DOG);

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static <T extends Dog> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double y, double z) {
		T dog = spawn(helper, type, x, y, z);
		dog.tame(owner);
		return dog;
	}

	private static void use(TestPlayer player, Dog dog, Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.interactOn(dog, InteractionHand.MAIN_HAND, dog.position());
	}

	private static Mob still(GameTestHelper helper, EntityType<? extends Mob> type, double x, double y, double z) {
		Mob mob = helper.spawn(type, new Vec3(x, y, z));
		mob.setPersistenceRequired();
		mob.removeAllGoals(goal -> true);
		return mob;
	}

	private static ItemEntity lay(GameTestHelper helper, Item item, double x, double y, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		ItemEntity lying = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(item), 0, 0, 0);
		helper.getLevel().addFreshEntity(lying);
		return lying;
	}

	private static ItemEntity toss(GameTestHelper helper, Entity thrower, Item item, double x, double y, double z) {
		ItemEntity lying = lay(helper, item, x, y, z);
		lying.setThrower(thrower);
		lying.setDefaultPickUpDelay();
		return lying;
	}

	private static boolean isUnhurt(LivingEntity creature) {
		return creature.isAlive() && creature.getHealth() == creature.getMaxHealth();
	}

	// ---- All of them ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void everyNewBreedIsADogLikeTheOthers(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		int[] coats = {3, 4, 3, 4, 3, 4, 4};
		for (int i = 0; i < NEW.size(); i++) {
			String name = EntityType.getKey(NEW.get(i)).getPath();
			Dog dog = spawn(helper, NEW.get(i), 11.5, 1, 11.5);
			use(player, dog, Items.BONE);
			use(player, dog, Items.BEEF);
			check(helper, !dog.isTame(), name + " is too easily won");
			use(player, dog, Items.BONE);
			check(helper, dog.isTame() && dog.isOwnedBy(player) && dog.collar() != null, name + " was not won by three meals");
			for (Order order : List.of(Order.SIT, Order.STAY_HOME, Order.FOLLOW)) {
				use(player, dog, Items.AIR);
				check(helper, dog.keeping().order() == order, name + " should " + order);
			}
			dog.setVariant(coats[i] - 1);
			Dog loaded = saveAndLoad(helper, dog);
			check(helper, loaded.isOwnedBy(player) && loaded.variant() == coats[i] - 1 && loaded.collar() != null, name + " was lost on saving");
			Dog puppy = (Dog) dog.getBreedOffspring(helper.getLevel(), dog);
			check(helper, puppy.getType() == NEW.get(i) && puppy.variant() == coats[i] - 1 && puppy.isOwnedBy(player), name + " has odd puppies");
			Set<Integer> seen = new HashSet<>();
			for (int n = 0; n < 100; n++) {
				Dog stray = helper.spawn(NEW.get(i), new Vec3(16.5, 1, 11.5));
				stray.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(stray.blockPosition()),
						EntitySpawnReason.NATURAL, null);
				seen.add(stray.variant());
				stray.discard();
			}
			check(helper, seen.size() == coats[i], name + " has coats " + seen);
			dog.discard();
		}
		player.leave();
		helper.succeed();
	}

	// ---- Tricks ----

	/** The whole lesson as a player gives it, with a dog of an old and one of a new breed. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void dogsLearnTricksFromTreats(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 13.5, 1, 11.5);
		List<Dog> dogs = List.of(pet(helper, PetAnimals.TERRIER, player, 11.5, 1, 10.5), pet(helper, PetAnimals.CORGI, player, 11.5, 1, 12.5));
		int[] treats = {0, 0};
		helper.onEachTick(() -> {
			for (int i = 0; i < 2; i++) {
				Dog dog = dogs.get(i);
				if (helper.getTick() % 5 != 0 || dog.training().knows(Trick.LIE_DOWN)) {
					continue;
				}
				use(stranger, dog, Items.STICK);
				if (dog.act().trick() == null) {
					use(player, dog, Items.STICK);
				} else if (dog.training().deservesTreat(helper.getLevel().getGameTime())) {
					use(player, dog, Items.BONE);
					check(helper, player.getMainHandItem().isEmpty(), "the treat was not eaten");
					treats[i]++;
				}
				check(helper, !dog.isInLove(), "a lesson is not a wedding");
				check(helper, dog.keeping().order() == Order.FOLLOW, "a stick is no order");
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> dogs.forEach(dog -> check(helper, dog.training().knows(Trick.LIE_DOWN), "still learning " + dog.training().rewards())))
				.thenExecute(() -> {
					for (int i = 0; i < 2; i++) {
						check(helper, treats[i] == 3 * Training.LESSONS, "took " + treats[i] + " treats");
						Dog dog = dogs.get(i);
						check(helper, dog.training().knows(Trick.SIT) && dog.training().knows(Trick.GIVE_PAW), "learned them out of order");
						check(helper, saveAndLoad(helper, dog).training().rewards().equals(dog.training().rewards()), "forgot them");
						check(helper, dog.keeping().isCheerful(), "learning is fun");
					}
					player.leave();
					stranger.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void everyDogShowsEveryTrick(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 16.5, 1, 11.5);
		List<EntityType<? extends Dog>> all = new ArrayList<>(OLD);
		all.addAll(NEW);
		List<Dog> dogs = new ArrayList<>();
		List<Set<Trick>> shown = new ArrayList<>();
		for (int i = 0; i < all.size(); i++) {
			Dog dog = pet(helper, all.get(i), player, 6.5 + 2 * i, 1, 8.5);
			// A trick is more than an order: it does them sitting, too.
			dog.keeping().order(Order.SIT);
			dogs.add(dog);
			shown.add(EnumSet.noneOf(Trick.class));
		}
		helper.onEachTick(() -> {
			for (int i = 0; i < dogs.size(); i++) {
				Dog dog = dogs.get(i);
				if (dog.act().trick() != null) {
					shown.get(i).add(dog.act().trick());
				} else if (shown.get(i).size() < Trick.values().length) {
					dog.perform(Trick.values()[shown.get(i).size()], player);
				}
			}
		});
		helper.succeedWhen(() -> {
			for (int i = 0; i < dogs.size(); i++) {
				check(helper, shown.get(i).size() == Trick.values().length && dogs.get(i).act() == Dog.Act.NONE,
						EntityType.getKey(all.get(i)).getPath() + " showed only " + shown.get(i));
				check(helper, dogs.get(i).isOrderedToSit() && dogs.get(i).isInSittingPose(), "forgot that it was told to sit");
			}
			player.leave();
		});
	}

	// ---- The stick ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void aThrownStickComesBack(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		TestPlayer other = TestPlayer.join(helper, 6.5, 1, 1.5);
		pet(helper, PetAnimals.SHEEPDOG, player, 7.5, 1, 11.5);
		Dog sits = pet(helper, PetAnimals.HUSKY, player, 14.5, 1, 14.5);
		sits.keeping().order(Order.SIT);
		ItemEntity others = toss(helper, other, Items.STICK, 14.5, 1, 12.5);
		ItemEntity stone = toss(helper, player, Items.COBBLESTONE, 14.5, 1, 10.5);
		toss(helper, player, Items.STICK, 15.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.STICK) == 1, "no stick came back"))
				.thenExecute(() -> toss(helper, player, Items.STICK, 14.5, 1, 8.5))
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.STICK) == 2, "it does not play twice"))
				.thenExecute(() -> {
					check(helper, others.isAlive() && stone.isAlive(), "took what was not thrown for it");
					check(helper, sits.getMainHandItem().isEmpty(), "a sitting dog ran");
					player.leave();
					other.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void whatADogCarriesIsNeverLost(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.CORGI, player, 16.5, 1, 11.5);
		dog.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		check(helper, saveAndLoad(helper, dog).getMainHandItem().is(Items.STICK), "lost on saving");
		dog.kill(helper.getLevel());
		List<ItemEntity> left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), lying -> lying.getItem().is(Items.STICK));
		check(helper, left.size() == 1 && dog.getMainHandItem().isEmpty(), left.size() + " sticks were left");
		player.leave();
		helper.succeed();
	}

	// ---- Doberman ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 900)
	public void theDobermanGuardsItsHome(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 2.5);
		Dog dog = pet(helper, PetAnimals.DOBERMAN, player, 16.5, 1, 11.5);
		dog.keeping().order(Order.STAY_HOME);
		// Without a will of its own it would be knocked out of the dog's home. A living one comes back.
		fill(helper, 23, 1, 6, 23, 3, 16, Blocks.STONE);
		fill(helper, 19, 1, 6, 23, 3, 6, Blocks.STONE);
		fill(helper, 19, 1, 16, 23, 3, 16, Blocks.STONE);
		Mob zombie = still(helper, EntityTypes.ZOMBIE, 21.5, 1, 11.5);
		Mob creeper = still(helper, EntityTypes.CREEPER, 13.5, 1, 8.5);
		Mob calm = still(helper, EntityTypes.ENDERMAN, 13.5, 1, 14.5);
		Mob named = still(helper, EntityTypes.ZOMBIE, 18.5, 1, 7.5);
		named.setCustomName(Component.literal("Bub"));
		Mob cow = still(helper, EntityTypes.COW, 18.5, 1, 14.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !zombie.isAlive(), "lets a zombie walk about"))
				.thenIdle(150)
				.thenExecute(() -> {
					check(helper, isUnhurt(creeper), "bit a creeper");
					check(helper, calm.isAlive() && dog.getTarget() == null, "picked a quarrel");
					check(helper, isUnhurt(named) && isUnhurt(cow), "bit somebody's pet");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 400)
	public void aDobermanOnAWalkStartsNoFights(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.DOBERMAN, player, 16.5, 1, 11.5);
		Mob zombie = still(helper, EntityTypes.ZOMBIE, 21.5, 1, 11.5);
		helper.onEachTick(() -> check(helper, dog.getTarget() == null && isUnhurt(zombie), "attacked"));
		helper.startSequence().thenIdle(200).thenExecute(player::leave).thenSucceed();
	}

	// ---- Pomeranian ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void thePomeranianYapsAtACreeperBehindAWall(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.POMERANIAN, player, 10.5, 1, 11.5);
		dog.keeping().order(Order.SIT);
		fill(helper, 14, 1, 0, 14, 4, 23, Blocks.STONE);
		boolean[] yapped = {false};
		helper.onEachTick(() -> yapped[0] |= dog.act() == Dog.Act.SPEAKS);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, !yapped[0], "yaps at nothing");
					still(helper, EntityTypes.CREEPER, 18.5, 1, 11.5);
				})
				.thenWaitUntil(() -> check(helper, yapped[0], "said nothing"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Stabyhoun ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void theStabyhounPointsAtGameOnceEach(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.STABYHOUN, player, 9.5, 1, 11.5);
		Mob rabbit = still(helper, EntityTypes.RABBIT, 18.5, 1, 11.5);
		Mob pig = still(helper, EntityTypes.PIG, 9.5, 1, 18.5);
		int[] points = {0};
		boolean[] pointing = {false};
		helper.onEachTick(() -> {
			boolean now = dog.act() == Dog.Act.POINT;
			points[0] += now && !pointing[0] ? 1 : 0;
			pointing[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pointing[0], "smells nothing"))
				.thenIdle(30)
				.thenExecute(() -> {
					Vec3 way = rabbit.position().subtract(dog.position()).multiply(1, 0, 1).normalize();
					check(helper, way.dot(Vec3.directionFromRotation(0, dog.getYRot())) > 0.9, "points somewhere else");
				})
				.thenIdle(700)
				.thenExecute(() -> {
					check(helper, points[0] == 1, "pointed " + points[0] + " times at one rabbit");
					check(helper, isUnhurt(rabbit) && isUnhurt(pig), "a pointer does not bite");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1200)
	public void theStabyhounBringsGameAndWhatFloats(GameTestHelper helper) {
		riverbank(helper);
		TestPlayer player = TestPlayer.join(helper, 8.5, 4, 11.5);
		pet(helper, PetAnimals.STABYHOUN, player, 9.5, 4, 11.5);
		// Meat in the hand would tempt it.
		player.getInventory().setSelectedSlot(8);
		lay(helper, Items.CHICKEN, 8.5, 4, 19.5);
		lay(helper, Items.ARROW, 19.5, 4, 11.5);
		ItemEntity stone = lay(helper, Items.COBBLESTONE, 8.5, 4, 4.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.CHICKEN) == 1, "left the bird"))
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.ARROW) == 1, "is afraid of water"))
				.thenExecute(() -> {
					check(helper, stone.isAlive(), "brings rubbish");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Husky ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void theHuskyIsAtHomeInTheSnow(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 15, 0, 23, Blocks.SNOW_BLOCK);
		fill(helper, 16, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Dog onSnow = pet(helper, PetAnimals.HUSKY, player, 7.5, 1, 11.5);
		Dog onGrass = pet(helper, PetAnimals.HUSKY, player, 24.5, 1, 11.5);
		onSnow.keeping().order(Order.SIT);
		onGrass.keeping().order(Order.SIT);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, onSnow.getAttributeValue(Attributes.MOVEMENT_SPEED) > 1.3 * onGrass.getAttributeValue(Attributes.MOVEMENT_SPEED), "no quicker on snow");
					check(helper, !onSnow.canFreeze(), "a husky freezes");
					check(helper, !player.hasEffect(MobEffects.SPEED), "pulls without a lead");
					onSnow.setLeashedTo(player, true);
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, player.hasEffect(MobEffects.SPEED), "does not pull");
					Vec3 grass = helper.absoluteVec(new Vec3(22.5, 1, 11.5));
					onSnow.dropLeash();
					onSnow.teleportTo(grass.x, grass.y, grass.z);
				})
				.thenIdle(70)
				.thenExecute(() -> {
					check(helper, !player.hasEffect(MobEffects.SPEED), "pulls from afar");
					check(helper, onSnow.getAttributeValue(Attributes.MOVEMENT_SPEED) == onGrass.getAttributeValue(Attributes.MOVEMENT_SPEED), "took the snow along");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Corgi ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 2000)
	public void theCorgiGathersCattle(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 16.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.CORGI, player, 17.5, 1, 11.5);
		List<Animal> herd = new ArrayList<>();
		for (double[] at : new double[][] {{3.5, 4.5}, {28.5, 18.5}}) {
			Animal cow = helper.spawn(EntityTypes.COW, new Vec3(at[0], 1, at[1]));
			cow.setPersistenceRequired();
			herd.add(cow);
		}
		Mob sheep = still(helper, EntityTypes.SHEEP, 4.5, 1, 19.5);
		boolean[] near = {false, false};
		player.sneak(true);
		helper.onEachTick(() -> {
			for (int i = 0; i < 2; i++) {
				near[i] |= Math.hypot(herd.get(i).getX() - player.getX(), herd.get(i).getZ() - player.getZ()) < 6;
			}
		});
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					use(player, dog, Items.WHEAT);
					check(helper, dog.isAtWork(), "does not understand");
				})
				.thenWaitUntil(() -> check(helper, !dog.isAtWork(), "still at it"))
				.thenExecute(() -> {
					check(helper, near[0] && near[1], "left a cow behind");
					check(helper, sheep.distanceTo(player) > 9, "sheep are not its trade");
					herd.forEach(cow -> check(helper, isUnhurt(cow), "it bit one"));
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Dachshund ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void theDachshundHuntsAndSmellsSilverfish(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.DACHSHUND, player, 11.5, 1, 11.5);
		Mob vermin = still(helper, EntityTypes.SILVERFISH, 16.5, 1, 11.5);
		Mob rabbit = still(helper, EntityTypes.RABBIT, 13.5, 1, 13.5);
		BlockPos nest = new BlockPos(12, 1, 8);
		boolean[] pointed = {false};
		helper.onEachTick(() -> pointed[0] |= dog.act() == Dog.Act.POINT);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !vermin.isAlive(), "lets vermin live"))
				.thenExecute(() -> {
					check(helper, !pointed[0], "points at nothing");
					helper.setBlock(nest, Blocks.INFESTED_STONE);
				})
				.thenWaitUntil(() -> check(helper, pointed[0], "does not smell the nest"))
				.thenExecute(() -> {
					check(helper, isUnhurt(rabbit), "bit a rabbit");
					helper.assertBlockPresent(Blocks.INFESTED_STONE, nest);
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Greyhound ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void theGreyhoundCatchesOneRabbitAndRests(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.GREYHOUND, player, 7.5, 1, 11.5);
		Mob named = still(helper, EntityTypes.RABBIT, 9.5, 1, 13.5);
		named.setCustomName(Component.literal("Flopsy"));
		// With a will of its own: it runs for its life.
		Animal rabbit = helper.spawn(EntityTypes.RABBIT, new Vec3(18.5, 1, 11.5));
		for (EntityType<? extends Dog> other : List.of(PetAnimals.SHEEPDOG, PetAnimals.HUSKY, PetAnimals.DOBERMAN)) {
			Dog slower = spawn(helper, other, 2.5, 1, 2.5);
			check(helper, dog.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) > 1.2 * slower.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), "is not the fastest");
			slower.discard();
		}
		Mob[] second = {null};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !rabbit.isAlive(), "too slow for a rabbit"))
				.thenExecute(() -> second[0] = still(helper, EntityTypes.RABBIT, 14.5, 1, 9.5))
				.thenIdle(300)
				.thenExecute(() -> {
					check(helper, isUnhurt(second[0]), "hunts without end");
					check(helper, isUnhurt(named), "bit a named rabbit");
					player.leave();
				})
				.thenSucceed();
	}
}
