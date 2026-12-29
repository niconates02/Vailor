package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import com.vailor.wilds.infrastructure.pets.dogs.MountainDog;
import com.vailor.wilds.infrastructure.pets.dogs.StraySpawner;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The four breeds, each at its own trade, and where they come from. */
public final class PetDogsTest {
	private static final List<EntityType<? extends Dog>> BREEDS =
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

	private static void move(GameTestHelper helper, TestPlayer player, double x, double y, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		player.teleportTo(at.x, at.y, at.z);
	}

	private static double flat(LivingEntity a, LivingEntity b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	// ---- All of them ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aStrayIsWonWithThreeMeals(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		for (EntityType<? extends Dog> breed : BREEDS) {
			Dog dog = spawn(helper, breed, 11.5, 1, 11.5);
			use(player, dog, Items.BONE);
			use(player, dog, Items.BEEF);
			check(helper, !dog.isTame(), "too easily won");
			use(player, dog, Items.BONE);
			check(helper, dog.isTame() && dog.isOwnedBy(player), "not won by three meals");
			dog.setVariant(2);
			Dog loaded = saveAndLoad(helper, dog);
			check(helper, loaded.isOwnedBy(player) && loaded.variant() == 2 && loaded.collar() != null, "lost on saving");
			dog.discard();
		}
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aPuppyTakesAfterOneParentInEverything(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Dog mother = pet(helper, PetAnimals.SHEEPDOG, player, 11.5, 1, 11.5);
		Dog father = pet(helper, PetAnimals.TERRIER, player, 12.5, 1, 11.5);
		mother.setVariant(0);
		father.setVariant(2);
		mother.setInLove(player);
		father.setInLove(player);
		check(helper, mother.canMate(father), "breeds should mix");
		Set<String> litter = new HashSet<>();
		for (int i = 0; i < 60; i++) {
			Dog puppy = (Dog) mother.getBreedOffspring(helper.getLevel(), father);
			check(helper, puppy.isOwnedBy(player), "a puppy of the family is born tame");
			litter.add(EntityType.getKey(puppy.getType()).getPath() + puppy.variant());
		}
		check(helper, litter.equals(Set.of("sheepdog0", "terrier2")), "odd puppies: " + litter);
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void mixedParentsReallyBreed(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Dog mother = pet(helper, PetAnimals.HOUND, player, 11.5, 1, 11.5);
		Dog father = pet(helper, PetAnimals.MOUNTAIN_DOG, player, 14.5, 1, 11.5);
		use(player, mother, Items.BONE);
		use(player, father, Items.BONE);
		helper.succeedWhen(() -> {
			check(helper, helper.getLevel().getEntitiesOfClass(Dog.class, helper.getBounds(), Dog::isBaby).size() == 1, "no puppy");
			check(helper, mother.getAge() > 0 && father.getAge() > 0, "parents need a rest");
			player.leave();
		});
	}

	// ---- Sheepdog ----

	private static Animal animal(GameTestHelper helper, EntityType<? extends Animal> type, double x, double z) {
		Animal animal = helper.spawn(type, new Vec3(x, 1, z));
		animal.setPersistenceRequired();
		return animal;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2000)
	public void theSheepdogGathersWhatItWasAskedFor(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 16.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.SHEEPDOG, player, 17.5, 1, 11.5);
		List<Animal> flock = List.of(animal(helper, EntityTypes.SHEEP, 3.5, 4.5), animal(helper, EntityTypes.SHEEP, 5.5, 19.5),
				animal(helper, EntityTypes.COW, 28.5, 18.5));
		// Without a will of its own: if it walks, the dog drives it.
		Animal pig = animal(helper, EntityTypes.PIG, 28.5, 3.5);
		pig.removeAllGoals(goal -> true);
		Animal fenced = animal(helper, EntityTypes.SHEEP, 28.5, 11.5);
		for (BlockPos pos : BlockPos.betweenClosed(27, 1, 10, 29, 1, 12)) {
			if (pos.getX() != 28 || pos.getZ() != 11) {
				helper.setBlock(pos, Blocks.OAK_FENCE);
			}
		}
		boolean[] near = new boolean[flock.size()];
		boolean[] pigDriven = {false};
		player.sneak(true);
		helper.onEachTick(() -> {
			for (int i = 0; i < near.length; i++) {
				near[i] |= flat(flock.get(i), player) < 6;
			}
			pigDriven[0] |= dog.isAtWork() && flat(pig, player) < 6;
		});
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					use(player, dog, Items.WHEAT);
					check(helper, dog.isAtWork(), "does not understand");
				})
				.thenWaitUntil(() -> check(helper, !dog.isAtWork(), "still at it"))
				.thenExecute(() -> {
					check(helper, near[0] && near[1] && near[2], "left some behind: " + near[0] + near[1] + near[2]);
					check(helper, !pigDriven[0], "a pig does not eat wheat");
					// It may be in the middle of a hop.
					BlockPos pen = helper.absolutePos(new BlockPos(28, 1, 11));
					check(helper, fenced.getBlockX() == pen.getX() && fenced.getBlockZ() == pen.getZ(), "through a fence?");
					flock.forEach(animal -> check(helper, animal.getHealth() == animal.getMaxHealth(), "it bit one"));
					check(helper, dog.keeping().isCheerful(), "work well done is its own reward");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Hound ----

	/** The owner follows the dog at a walk. */
	private static void walkAfter(TestPlayer player, Dog dog) {
		Vec3 way = dog.position().subtract(player.position()).multiply(1, 0, 1);
		if (way.length() > 3) {
			Vec3 to = player.position().add(way.normalize().scale(0.2));
			player.teleportTo(to.x, to.y, to.z);
		}
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void theHoundLeadsToWhatLeftTheDrop(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 11.5);
		Dog dog = pet(helper, PetAnimals.HOUND, player, 3.5, 1, 11.5);
		Animal cow = animal(helper, EntityTypes.COW, 14.5, 3.5);
		Animal pig = animal(helper, EntityTypes.PIG, 28.5, 18.5);
		pig.setNoAi(true);
		cow.setNoAi(true);
		player.sneak(true);
		boolean[] walks = {false};
		helper.onEachTick(() -> {
			if (walks[0]) {
				walkAfter(player, dog);
			}
		});
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> use(player, dog, Items.PORKCHOP))
				.thenIdle(200)
				.thenExecute(() -> {
					check(helper, dog.isAtWork() && dog.distanceTo(player) < 13, "ran off without its owner, or gave up");
					check(helper, dog.distanceTo(player) > 5, "does not lead");
					walks[0] = true;
				})
				.thenWaitUntil(() -> check(helper, dog.act() == Dog.Act.POINT, "has not found it"))
				.thenExecute(() -> check(helper, dog.distanceTo(pig) < 6 && dog.distanceTo(cow) > 8, "points at the wrong one"))
				.thenWaitUntil(() -> check(helper, !dog.isAtWork(), "still pointing"))
				.thenExecute(() -> {
					check(helper, pig.isAlive() && pig.getHealth() == pig.getMaxHealth(), "it bit the pig");
					use(player, dog, Items.NETHER_STAR);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, !dog.isAtWork(), "follows a trail that is not there");
					use(player, dog, Items.WHEAT);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, dog.isAtWork(), "wheat is what cows eat");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Terrier ----

	private static void deepEarth(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 2, 23, Blocks.DIRT);
		fill(helper, 0, 3, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 800)
	public void theTerrierUncoversWhatIsBuriedAndLeavesItThere(GameTestHelper helper) {
		deepEarth(helper);
		BlockPos find = new BlockPos(16, 1, 14);
		BlockPos someones = new BlockPos(9, 2, 11);
		helper.setBlock(find, Blocks.SUSPICIOUS_GRAVEL);
		helper.setBlock(someones, Blocks.CHEST);
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 11.5);
		Dog dog = pet(helper, PetAnimals.TERRIER, player, 11.5, 4, 11.5);
		player.sneak(true);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> use(player, dog, Items.STICK))
				.thenWaitUntil(() -> check(helper, helper.getBlockState(find.above()).isAir(), "not uncovered"))
				.thenWaitUntil(() -> check(helper, !dog.isAtWork(), "still digging"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(find).is(Blocks.SUSPICIOUS_GRAVEL), "took what the brush is for");
					check(helper, helper.getBlockState(someones.above()).is(Blocks.GRASS_BLOCK), "dug up somebody's own chest");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 800)
	public void theTerrierDigsOnlyWhereItsOwnerMay(GameTestHelper helper) {
		deepEarth(helper);
		BlockPos find = new BlockPos(14, 2, 11);
		helper.setBlock(find, Blocks.SUSPICIOUS_SAND);
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 11.5);
		Dog dog = pet(helper, PetAnimals.TERRIER, player, 11.5, 4, 11.5);
		player.setMode(GameType.ADVENTURE);
		dog.sendToWork(new ItemStack(Items.STICK));
		boolean[] pointed = {false};
		helper.onEachTick(() -> pointed[0] |= dog.act() == Dog.Act.POINT);
		helper.startSequence()
				.thenIdle(5)
				.thenWaitUntil(() -> check(helper, !dog.isAtWork(), "still at it"))
				.thenExecute(() -> {
					check(helper, pointed[0], "should at least show the place");
					check(helper, helper.getBlockState(find.above()).is(Blocks.GRASS_BLOCK), "dug where its owner may not");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void theTerrierHuntsVerminAndNothingElse(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		pet(helper, PetAnimals.TERRIER, player, 11.5, 1, 11.5);
		LivingEntity vermin = helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new BlockPos(16, 1, 11));
		LivingEntity named = helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new BlockPos(13, 1, 13));
		named.setCustomName(Component.literal("Silver"));
		Animal chicken = animal(helper, EntityTypes.CHICKEN, 13.5, 10.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !vermin.isAlive(), "lets vermin live"))
				.thenIdle(100)
				.thenExecute(() -> {
					check(helper, named.isAlive() && named.getHealth() == named.getMaxHealth(), "hurt a named animal");
					check(helper, chicken.isAlive() && chicken.getHealth() == chicken.getMaxHealth(), "hurt a chicken");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Mountain dog ----

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), entity -> entity.getItem().is(item)).stream()
				.mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void thePackIsNeverLost(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		MountainDog dog = pet(helper, PetAnimals.MOUNTAIN_DOG, player, 11.5, 1, 11.5);
		use(player, dog, Items.CHEST);
		check(helper, dog.hasPack() && player.getMainHandItem().isEmpty(), "no pack");
		dog.pack().setItem(4, new ItemStack(Items.DIAMOND, 7));
		MountainDog loaded = saveAndLoad(helper, dog);
		check(helper, loaded.hasPack() && loaded.pack().getItem(4).getCount() == 7, "lost on saving");
		check(helper, dog.pack().getContainerSize() == 9, "a small pack");
		use(player, dog, Items.SHEARS);
		check(helper, !dog.hasPack() && dog.collar() != null, "shears take the pack first");
		check(helper, lying(helper, Items.DIAMOND) == 7 && lying(helper, Items.CHEST) == 1, "lost when taken off");
		use(player, dog, Items.CHEST);
		dog.pack().setItem(0, new ItemStack(Items.EMERALD, 3));
		dog.kill(helper.getLevel());
		check(helper, lying(helper, Items.EMERALD) == 3 && lying(helper, Items.CHEST) == 2, "lost when it died");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void nobodyFreezesBesideAMountainDog(GameTestHelper helper) {
		lawn(helper);
		TestPlayer warm = TestPlayer.join(helper, 4.5, 1, 11.5);
		TestPlayer cold = TestPlayer.join(helper, 26.5, 1, 11.5);
		helper.setBlock(new BlockPos(4, 1, 11), Blocks.POWDER_SNOW);
		helper.setBlock(new BlockPos(26, 1, 11), Blocks.POWDER_SNOW);
		MountainDog dog = pet(helper, PetAnimals.MOUNTAIN_DOG, warm, 6.5, 1, 11.5);
		dog.setOrderedToSit(true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, cold.isFullyFrozen(), "the snow is not cold"))
				.thenExecute(() -> {
					check(helper, warm.getTicksFrozen() < 30, "froze beside the dog: " + warm.getTicksFrozen());
					warm.leave();
					cold.leave();
				})
				.thenSucceed();
	}

	// ---- Strays ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 200)
	public void straysLiveNearVillagesAndStayFew(GameTestHelper helper) {
		lawn(helper);
		ServerLevel level = helper.getLevel();
		BlockPos bell = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos spot = helper.absolutePos(new BlockPos(16, 1, 11));
		check(helper, !StraySpawner.spawnAt(level, spot), "there is no village here");
		helper.setBlock(new BlockPos(4, 1, 4), Blocks.BELL);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> level.getPoiManager().take(type -> true, (type, pos) -> pos.equals(bell), bell, 2))
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, level.getPoiManager().getCountInRange(type -> true, bell, 2, PoiManager.Occupancy.IS_OCCUPIED) == 1,
							"the test could not make a village");
					int came = 0;
					for (int i = 0; i < 10; i++) {
						came += StraySpawner.spawnAt(level, spot.offset(i, 0, 0)) ? 1 : 0;
					}
					check(helper, came == 2, came + " strays came");
				})
				.thenSucceed();
	}
}
