package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.FairGame;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.BirdCageBlock;
import com.vailor.wilds.infrastructure.pets.PetGoods;
import com.vailor.wilds.infrastructure.pets.RabbitHutchBlock;
import com.vailor.wilds.infrastructure.pets.birds.Budgie;
import com.vailor.wilds.infrastructure.pets.birds.CageBird;
import com.vailor.wilds.infrastructure.pets.birds.CageBirds;
import com.vailor.wilds.infrastructure.pets.birds.Cockatiel;
import com.vailor.wilds.infrastructure.pets.cats.Bengal;
import com.vailor.wilds.infrastructure.pets.cats.HouseCat;
import com.vailor.wilds.infrastructure.pets.cats.HouseCats;
import com.vailor.wilds.infrastructure.pets.cats.MaineCoon;
import com.vailor.wilds.infrastructure.pets.cats.ScottishFold;
import com.vailor.wilds.infrastructure.pets.cats.Sphynx;
import com.vailor.wilds.infrastructure.pets.cats.StrayCatSpawner;
import com.vailor.wilds.infrastructure.pets.home.AngoraRabbit;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import com.vailor.wilds.infrastructure.pets.home.LopRabbit;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The breeds of cats, the small parrots with their cage, and the rabbits with their hutch. */
public final class NewPetsTest {
	private static final String DAWN = "vailor_wilds_test:dawn";
	private static final List<EntityType<? extends HouseCat>> CATS =
			List.of(HouseCats.MAINE_COON, HouseCats.SPHYNX, HouseCats.BENGAL, HouseCats.SCOTTISH_FOLD);
	private static final BlockPos CAGE = new BlockPos(12, 1, 11);
	private static final BlockPos HUTCH = new BlockPos(12, 1, 11);

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static <T extends WildAnimal> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double y, double z) {
		T pet = spawn(helper, type, x, y, z);
		pet.tame(owner);
		return pet;
	}

	private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
		T mob = helper.spawn(type, new Vec3(x, y, z));
		mob.setNoAi(true);
		mob.setPersistenceRequired();
		return mob;
	}

	private static void use(TestPlayer player, WildAnimal pet, Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.interactOn(pet, InteractionHand.MAIN_HAND, pet.position());
	}

	private static void click(GameTestHelper helper, BlockPos pos, TestPlayer player) {
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(pos, player);
	}

	private static BlockState cage(boolean open) {
		return PetGoods.BIRD_CAGE.defaultBlockState().setValue(BlockStateProperties.OPEN, open);
	}

	/** Both halves, as if placed: the front looks north, the right half is to the west. */
	private static void hutch(GameTestHelper helper, boolean open) {
		BlockState left = PetGoods.RABBIT_HUTCH.defaultBlockState().setValue(BlockStateProperties.OPEN, open);
		helper.getLevel().setBlock(helper.absolutePos(HUTCH), left, 2 | 16);
		helper.getLevel().setBlock(helper.absolutePos(HUTCH.west()), left.setValue(RabbitHutchBlock.RIGHT, true), 2 | 16);
	}

	private static boolean isIn(GameTestHelper helper, WildAnimal pet, BlockPos home) {
		return pet.isAlive() && pet.blockPosition().equals(helper.absolutePos(home));
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	// ---- What all share ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void allAreWonByTheirFoodAndStayWhoTheyAre(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		record Kind(EntityType<? extends WildAnimal> type, Item food, ResourceKey<Biome> home) {
		}
		for (Kind kind : List.of(new Kind(HouseCats.MAINE_COON, Items.COD, null), new Kind(HouseCats.SPHYNX, Items.SALMON, null),
				new Kind(HouseCats.BENGAL, Items.COD, null), new Kind(HouseCats.SCOTTISH_FOLD, Items.COD, null),
				new Kind(CageBirds.BUDGIE, Items.WHEAT_SEEDS, Biomes.SAVANNA), new Kind(CageBirds.COCKATIEL, Items.MELON_SEEDS, Biomes.WOODED_BADLANDS),
				new Kind(HomePets.LOP_RABBIT, Items.CARROT, Biomes.FLOWER_FOREST), new Kind(HomePets.ANGORA_RABBIT, Items.DANDELION, Biomes.BIRCH_FOREST))) {
			String name = EntityType.getKey(kind.type()).getPath();
			WildAnimal animal = spawn(helper, kind.type(), 11.5, 1, 11.5);
			use(player, animal, Items.STICK);
			check(helper, !animal.isTame() && animal.isPet(), name + " is won with a stick");
			for (int meal = 0; meal < 3; meal++) {
				check(helper, !animal.isTame(), name + " is won too soon");
				use(player, animal, kind.food());
			}
			check(helper, animal.isOwnedBy(player), name + " was not won with three meals");
			check(helper, FairGame.isKept(animal), name + " would be hunted");
			animal.setVariant(1);
			animal.keeping().order(Order.STAY_HOME);
			WildAnimal loaded = saveAndLoad(helper, animal);
			check(helper, loaded.isOwnedBy(player) && loaded.variant() == 1 && loaded.keeping().order() == Order.STAY_HOME, name + " is another after saving");
			check(helper, kind.home() == null ? !spawnsIn(helper, kind.type(), MobCategory.CREATURE, Biomes.PLAINS)
					: spawnsIn(helper, kind.type(), MobCategory.CREATURE, kind.home()) && !spawnsIn(helper, kind.type(), MobCategory.CREATURE, Biomes.TAIGA),
					name + " in the wrong place");
			animal.discard();
		}
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aKittenTakesAfterOneParent(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		HouseCat mother = pet(helper, HouseCats.MAINE_COON, player, 12.5, 1, 11.5);
		HouseCat father = pet(helper, HouseCats.SPHYNX, player, 14.5, 1, 11.5);
		mother.setVariant(0);
		father.setVariant(2);
		mother.setInLove(player);
		father.setInLove(player);
		check(helper, mother.canMate(father), "breeds do not mix");
		int coons = 0;
		for (int i = 0; i < 60; i++) {
			WildAnimal kitten = (WildAnimal) mother.getBreedOffspring(helper.getLevel(), father);
			boolean coon = kitten.getType() == HouseCats.MAINE_COON;
			check(helper, kitten.variant() == (coon ? 0 : 2) && (coon || kitten.getType() == HouseCats.SPHYNX) && kitten.isOwnedBy(player), "a mongrel");
			coons += coon ? 1 : 0;
		}
		check(helper, coons > 10 && coons < 50, coons + " of 60 like their mother");
		player.leave();
		helper.succeed();
	}

	// ---- Cats ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void creepersRunFromEveryBreed(GameTestHelper helper) {
		lawn(helper);
		for (int i = 0; i < CATS.size(); i++) {
			fill(helper, 0, 1, 5 + i * 5, 31, 3, 5 + i * 5, Blocks.GLASS);
			still(helper, CATS.get(i), 6.5, 1, 3 + i * 5);
		}
		List<Mob> creepers = new java.util.ArrayList<>();
		for (int i = 0; i < CATS.size(); i++) {
			creepers.add(helper.spawn(EntityTypes.CREEPER, new Vec3(10, 1, 3 + i * 5)));
		}
		boolean[] ran = new boolean[CATS.size()];
		helper.onEachTick(() -> {
			for (int i = 0; i < ran.length; i++) {
				ran[i] |= creepers.get(i).position().x - helper.absoluteVec(new Vec3(6.5, 1, 1)).x > 5.5;
			}
		});
		helper.succeedWhen(() -> {
			for (int i = 0; i < ran.length; i++) {
				check(helper, ran[i], "the creeper is not afraid of " + CATS.get(i));
			}
		});
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 200)
	public void phantomsBreakOffNearACat(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Phantom far = still(helper, EntityTypes.PHANTOM, 10.5, 6, 11.5);
		far.setTarget(player);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, far.getTarget() == player, "the test means nothing");
					pet(helper, HouseCats.SPHYNX, player, 12.5, 1, 11.5);
				})
				.thenWaitUntil(() -> check(helper, far.getTarget() == null, "still dives"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 600)
	public void aCatCurlsUpAtTheFootOfItsOwnersBed(GameTestHelper helper) {
		lawn(helper);
		BlockPos head = new BlockPos(10, 1, 11);
		BlockState bed = Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
		helper.getLevel().setBlock(helper.absolutePos(head), bed.setValue(BedBlock.PART, BedPart.HEAD), 2 | 16);
		helper.getLevel().setBlock(helper.absolutePos(head.east()), bed, 2 | 16);
		TestPlayer player = TestPlayer.join(helper, 10.5, 2, 11.5);
		HouseCat cat = pet(helper, HouseCats.SCOTTISH_FOLD, player, 16.5, 1, 14.5);
		player.startSleeping(helper.absolutePos(head));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, cat.isResting() && isIn(helper, cat, head.east()), "sleeps elsewhere: " + helper.relativeVec(cat.position())))
				.thenIdle(110)
				.thenExecute(() -> player.stopSleepInBed(false, false))
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, !cat.isResting(), "sleeps on");
					check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "a gift in the middle of the night");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAWN)
	public void theFoldAlwaysHasAGiftAndTheOthersMostly(GameTestHelper helper) {
		lawn(helper);
		ScottishFold fold = still(helper, HouseCats.SCOTTISH_FOLD, 8.5, 1, 11.5);
		MaineCoon coon = still(helper, HouseCats.MAINE_COON, 16.5, 1, 11.5);
		int ofFold = 0;
		int ofCoon = 0;
		for (int i = 0; i < 100; i++) {
			ofFold += fold.bringMorningGift(helper.getLevel()) ? 1 : 0;
			ofCoon += coon.bringMorningGift(helper.getLevel()) ? 1 : 0;
		}
		check(helper, ofFold == 100 && ofCoon > 45 && ofCoon < 92, ofFold + " and " + ofCoon + " gifts");
		check(helper, !helper.getEntities(EntityTypes.ITEM).isEmpty(), "gifts of nothing");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void theMaineCoonHuntsVerminButNotWhatHasAName(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		pet(helper, HouseCats.MAINE_COON, player, 8.5, 1, 11.5);
		Mob vermin = still(helper, EntityTypes.SILVERFISH, 13.5, 1, 11.5);
		Mob friend = still(helper, EntityTypes.SILVERFISH, 13.5, 1, 14.5);
		friend.setCustomName(Component.literal("Silver"));
		Mob chicken = still(helper, EntityTypes.CHICKEN, 11.5, 1, 8.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !vermin.isAlive(), "leaves it alone"))
				.thenIdle(100)
				.thenExecute(() -> {
					check(helper, friend.getHealth() == friend.getMaxHealth() && chicken.getHealth() == chicken.getMaxHealth(), "bites friends");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void theSphynxPurrsAHurtOwnerBetterButOnlyOneWhoRests(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		player.getFoodData().setFoodLevel(10);
		player.setHealth(10);
		Sphynx sphynx = pet(helper, HouseCats.SPHYNX, player, 12.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(200, () -> {
					Vec3 at = helper.absoluteVec(new Vec3(6.5 + (helper.getTick() % 2) * 0.2, 1, 11.5));
					player.teleportTo(at.x, at.y, at.z);
					check(helper, player.getHealth() == 10, "heals somebody who walks about");
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() >= 13, "no better: " + player.getHealth()))
				.thenExecute(() -> {
					check(helper, sphynx.distanceTo(player) < 2.5, "from afar");
					player.setHealth(player.getMaxHealth());
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, !sphynx.isInSittingPose(), "stays seated");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void theBengalCatchesOneFishADay(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 14, 0, 8, 18, 0, 14, Blocks.WATER);
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		Bengal bengal = pet(helper, HouseCats.BENGAL, player, 10.5, 1, 11.5);
		boolean[] pawed = new boolean[1];
		helper.onEachTick(() -> pawed[0] |= bengal.isPosing());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, fish(helper) == 1, "no fish"))
				.thenExecute(() -> check(helper, pawed[0] && !bengal.isInWater(), "from where?"))
				.thenExecuteFor(600, () -> check(helper, fish(helper) == 1, "a second fish"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	private static int fish(GameTestHelper helper) {
		return lying(helper, Items.COD) + lying(helper, Items.SALMON) + lying(helper, Items.TROPICAL_FISH);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 200)
	public void strayCatsLiveNearVillagesAndStayFew(GameTestHelper helper) {
		lawn(helper);
		ServerLevel level = helper.getLevel();
		BlockPos bell = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos spot = helper.absolutePos(new BlockPos(12, 1, 11));
		check(helper, !StrayCatSpawner.spawnAt(level, spot), "there is no village here");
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
						came += StrayCatSpawner.spawnAt(level, spot.offset(i, 0, 0)) ? 1 : 0;
					}
					check(helper, came == 2, came + " strays came");
				})
				.thenSucceed();
	}

	// ---- Birds ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void aShutCageKeepsItsBirdSafeAndABrokenOneFreesIt(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(CAGE, cage(true));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		CageBird bird = pet(helper, CageBirds.BUDGIE, player, 10.5, 1, 11.5);
		bird.setVariant(2);
		CageBird[] caged = new CageBird[1];
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, bird.climbOnto(player), "will not ride");
					click(helper, CAGE, player);
					check(helper, player.getShoulderEntityLeft().isEmpty() && player.getShoulderEntityRight().isEmpty(), "still on the shoulder");
					check(helper, !helper.getBlockState(CAGE).getValue(BlockStateProperties.OPEN), "the door is open");
					List<Budgie> birds = helper.getEntities(CageBirds.BUDGIE);
					check(helper, birds.size() == 1 && birds.getFirst().variant() == 2 && birds.getFirst().isOwnedBy(player), "another bird");
					caged[0] = birds.getFirst();
				})
				.thenExecuteFor(300, () -> check(helper, isIn(helper, caged[0], CAGE), "got out: " + helper.relativeVec(caged[0].position())))
				.thenExecute(() -> {
					check(helper, caged[0].position().y - helper.absoluteVec(Vec3.ZERO).y > 1.2, "not on its perch");
					caged[0].hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 3);
					check(helper, caged[0].getHealth() == caged[0].getMaxHealth(), "hurt through the bars");
					WildAnimal loaded = saveAndLoad(helper, caged[0]);
					check(helper, loaded.keeping().isShutIn() && !loaded.comesAlong(), "free after saving");
					helper.getLevel().destroyBlock(helper.absolutePos(CAGE), true);
				})
				.thenWaitUntil(() -> check(helper, !caged[0].keeping().isShutIn() && caged[0].isAlive(), "not free"))
				.thenExecuteFor(40, () -> check(helper, caged[0].isAlive() && caged[0].getHealth() == caged[0].getMaxHealth(), "hurt"))
				.thenExecute(() -> {
					check(helper, lying(helper, PetGoods.BIRD_CAGE.asItem()) == 1, "no cage to pick up");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void aCageHasRoomForTwoAndAnOpenOneLetsThemOut(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 24, 1, 11, 24, 4, 11, Blocks.OAK_LOG);
		helper.setBlock(CAGE, cage(true));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		List<CageBird> birds = new java.util.ArrayList<>();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					for (int i = 0; i < 3; i++) {
						CageBird bird = i == 1 ? pet(helper, CageBirds.COCKATIEL, player, 10.5, 1, 11.5) : pet(helper, CageBirds.BUDGIE, player, 10.5, 1, 11.5);
						check(helper, bird.climbOnto(player), "will not ride");
						click(helper, CAGE, player);
					}
					check(helper, !player.getShoulderEntityLeft().isEmpty(), "three in a cage");
					birds.addAll(helper.getEntities(CageBirds.BUDGIE));
					birds.addAll(helper.getEntities(CageBirds.COCKATIEL));
					check(helper, birds.size() == 2, birds.size() + " birds");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					double apart = birds.get(0).position().distanceTo(birds.get(1).position());
					check(helper, apart > 0.25 && apart < 0.5, "sit " + apart + " apart");
					// The third leaves the shoulder, so that the next click means the door.
					check(helper, isIn(helper, birds.get(0), CAGE) && isIn(helper, birds.get(1), CAGE), "not in the cage");
					player.sneak(true);
					Vec3 up = helper.absoluteVec(new Vec3(9.5, 3, 11.5));
					player.teleportTo(up.x, up.y, up.z);
				})
				.thenWaitUntil(() -> check(helper, player.getShoulderEntityLeft().isEmpty(), "holds on"))
				.thenExecute(() -> {
					player.sneak(false);
					click(helper, CAGE, player);
					check(helper, helper.getBlockState(CAGE).getValue(BlockStateProperties.OPEN), "will not open");
				})
				.thenWaitUntil(() -> check(helper, birds.stream().noneMatch(bird -> isIn(helper, bird, CAGE)), "will not come out"))
				.thenExecute(() -> {
					check(helper, birds.stream().allMatch(bird -> bird.keeping().order() == Order.STAY_HOME), "forgot where they live");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void crouchingTakesABirdOutOntoTheShoulder(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(CAGE, cage(false));
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 10.5, 1, 13.5);
		CageBird bird = pet(helper, CageBirds.COCKATIEL, player, 12.5, 1.3, 11.5);
		bird.keeping().settleIn(helper.absolutePos(CAGE));
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					stranger.sneak(true);
					click(helper, CAGE, stranger);
					check(helper, stranger.getShoulderEntityLeft().isEmpty() && bird.isAlive(), "stolen");
					helper.setBlock(CAGE, cage(false));
					player.setShiftKeyDown(true);
					click(helper, CAGE, player);
					check(helper, !player.getShoulderEntityLeft().isEmpty() && bird.isRemoved(), "stays inside");
					player.leave();
					stranger.leave();
				})
				.thenSucceed();
	}

	/** One cage stands and is open, the other hangs high and is shut: its own bird finds its way in all the same. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void birdsReturnToTheirCagesAtNight(GameTestHelper helper) {
		lawn(helper);
		BlockPos high = new BlockPos(20, 4, 11);
		helper.setBlock(high.above(), Blocks.OAK_PLANKS);
		helper.setBlock(high, cage(false).setValue(BirdCageBlock.HANGING, true));
		helper.setBlock(CAGE, cage(true));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		CageBird first = pet(helper, CageBirds.BUDGIE, player, 7.5, 1, 7.5);
		CageBird second = pet(helper, CageBirds.COCKATIEL, player, 25.5, 1, 15.5);
		first.keeping().settleIn(helper.absolutePos(CAGE));
		second.keeping().settleIn(helper.absolutePos(high));
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, first.isResting() && isIn(helper, first, CAGE), "the first is at " + helper.relativeVec(first.position()));
					check(helper, second.isResting() && isIn(helper, second, high), "the second is at " + helper.relativeVec(second.position()));
				})
				.thenExecuteFor(200, () -> check(helper, isIn(helper, first, CAGE) && isIn(helper, second, high), "restless: " + helper.relativeVec(first.position()) + " and " + helper.relativeVec(second.position())))
				.thenExecute(() -> {
					check(helper, second.keeping().isShutIn() && !first.keeping().isShutIn(), "doors");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void theCockatielWhistlesATuneBackAndTheBudgieCopiesACow(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		Cockatiel cockatiel = pet(helper, CageBirds.COCKATIEL, player, 11.5, 1, 11.5);
		Cockatiel wild = spawn(helper, CageBirds.COCKATIEL, 11.5, 1, 14.5);
		Budgie budgie = pet(helper, CageBirds.BUDGIE, player, 13.5, 1, 11.5);
		cockatiel.keeping().order(Order.SIT);
		budgie.keeping().order(Order.SIT);
		budgie.copySomebody();
		check(helper, budgie.lastCopied() == null, "copies nobody");
		still(helper, EntityTypes.COW, 15.5, 1, 11.5);
		still(helper, EntityTypes.CREEPER, 27.5, 1, 20.5);
		budgie.copySomebody();
		check(helper, budgie.lastCopied() == EntityTypes.COW, "does not copy the cow");
		BlockPos note = new BlockPos(9, 1, 9);
		helper.setBlock(note, Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE, 7));
		boolean[] proud = new boolean[1];
		helper.onEachTick(() -> proud[0] |= cockatiel.isAlert());
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.useBlock(note, player))
				.thenIdle(8)
				.thenExecute(() -> helper.useBlock(note, player))
				.thenIdle(8)
				.thenExecute(() -> helper.useBlock(note, player))
				.thenIdle(20)
				.thenExecute(() -> check(helper, cockatiel.notesWhistled() == 0, "interrupts"))
				.thenWaitUntil(() -> check(helper, cockatiel.notesWhistled() == 3, "whistled " + cockatiel.notesWhistled()))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, cockatiel.notesWhistled() == 3 && wild.notesWhistled() == 0, "goes on and on");
					check(helper, proud[0], "its crest lies flat");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Rabbits ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void twoRabbitsShareAHutchAndABrokenOneFreesThem(GameTestHelper helper) {
		lawn(helper);
		hutch(helper, true);
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 7.5);
		LopRabbit lop = pet(helper, HomePets.LOP_RABBIT, player, 9.5, 1, 6.5);
		AngoraRabbit angora = pet(helper, HomePets.ANGORA_RABBIT, player, 15.5, 1, 6.5);
		lop.keeping().order(Order.STAY_HOME);
		angora.keeping().order(Order.STAY_HOME);
		check(helper, lop.keeping().bed() != null && angora.keeping().bed() != null && !lop.keeping().bed().equals(angora.keeping().bed()), "both in one half");
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, lop.isResting() && angora.isResting() && (isIn(helper, lop, HUTCH) || isIn(helper, lop, HUTCH.west())),
						"not in bed: " + helper.relativeVec(lop.position()) + ", " + helper.relativeVec(angora.position())))
				.thenExecute(() -> {
					click(helper, HUTCH.west(), player);
					check(helper, !helper.getBlockState(HUTCH).getValue(BlockStateProperties.OPEN) && !helper.getBlockState(HUTCH.west()).getValue(BlockStateProperties.OPEN),
							"half a gate");
				})
				.thenIdle(5)
				.thenExecuteFor(200, () -> check(helper, lop.keeping().isShutIn() && angora.keeping().isShutIn(), "got out"))
				.thenExecute(() -> {
					lop.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 3);
					check(helper, lop.getHealth() == lop.getMaxHealth(), "hurt through the wire");
					check(helper, saveAndLoad(helper, angora).keeping().isShutIn(), "free after saving");
					helper.getLevel().destroyBlock(helper.absolutePos(HUTCH.west()), true);
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(HUTCH).isAir(), "half a hutch");
					check(helper, lying(helper, PetGoods.RABBIT_HUTCH.asItem()) == 1, lying(helper, PetGoods.RABBIT_HUTCH.asItem()) + " hutches to pick up");
					check(helper, lop.isAlive() && angora.isAlive() && lop.getHealth() == lop.getMaxHealth() && !lop.keeping().isShutIn(), "not free and well");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void anAngoraGivesALittleWoolOnceADay(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 9.5, 1, 13.5);
		AngoraRabbit angora = pet(helper, HomePets.ANGORA_RABBIT, player, 11.5, 1, 11.5);
		angora.setVariant(1);
		use(stranger, angora, Items.BRUSH);
		check(helper, !angora.isBrushed(), "anybody may brush it");
		use(player, angora, Items.BRUSH);
		check(helper, angora.isBrushed() && player.getMainHandItem().getDamageValue() == 4, "not brushed");
		use(player, angora, Items.BRUSH);
		check(helper, lying(helper, Items.WOOL.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY)) == 1, "wrong wool");
		check(helper, saveAndLoad(helper, angora).isBrushed(), "grew back by saving");
		helper.runAfterDelay(20, () -> {
			check(helper, angora.isBrushed(), "grew back at once");
			player.leave();
			stranger.leave();
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 400)
	public void aRabbitThumpsWhenAMonsterIsNear(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		LopRabbit lop = pet(helper, HomePets.LOP_RABBIT, player, 8.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, !lop.isThumping(), "afraid of nothing"))
				.thenExecute(() -> still(helper, EntityTypes.HUSK, 16.5, 1, 11.5))
				.thenWaitUntil(() -> check(helper, lop.isThumping() && lop.isPosing(), "notices nothing"))
				.thenWaitUntil(() -> check(helper, !lop.isThumping() && !lop.isPosing(), "never stops"))
				.thenExecute(player::leave)
				.thenSucceed();
	}
}
