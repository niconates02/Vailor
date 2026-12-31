package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.DUSK;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.forest.Bear;
import com.vailor.wilds.infrastructure.forest.BearArmor;
import com.vailor.wilds.infrastructure.forest.BearCoat;
import com.vailor.wilds.infrastructure.forest.Boar;
import com.vailor.wilds.infrastructure.forest.Deer;
import com.vailor.wilds.infrastructure.forest.Duck;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.forest.Owl;
import com.vailor.wilds.infrastructure.forest.Squirrel;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class ForestTest {
	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	static void use(TestPlayer player, WildAnimal animal, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static <T extends WildAnimal> T hungry(T animal) {
		animal.setAppetite(new Appetite(0));
		return animal;
	}

	// ---- Bear ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void aBearFishesForItselfAndATameOneForItsOwner(GameTestHelper helper) {
		riverbank(helper);
		Bear wild = hungry(spawn(helper, ForestAnimals.BEAR, 8.5, 4, 6.5));
		Bear tame = hungry(spawn(helper, ForestAnimals.BEAR, 8.5, 4, 17.5));
		TestPlayer owner = TestPlayer.join(helper, 9.5, 4, 17.5);
		tame.tame(owner);
		tame.setOrderedToSit(false);
		wild.setNoAi(true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !tame.isHungry(), "the tame one caught nothing yet"))
				.thenWaitUntil(() -> check(helper, fish(helper) == 1, fish(helper) + " fish on the bank"))
				.thenExecute(() -> {
					// Or the wild one, or the owner, may pick that one up.
					tame.discard();
					helper.killAllEntitiesOfClass(ItemEntity.class);
					wild.setNoAi(false);
				})
				.thenWaitUntil(() -> check(helper, !wild.isHungry(), "the wild one caught nothing yet"))
				.thenExecute(() -> {
					check(helper, fish(helper) == 0, "the wild one left a fish lying");
					owner.leave();
				})
				.thenSucceed();
	}

	private static int fish(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, new BlockPos(14, 4, 12), 24).stream().map(ItemEntity::getItem)
				.filter(stack -> stack.is(Items.SALMON) || stack.is(Items.COD)).mapToInt(ItemStack::getCount).sum();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 2500)
	public void aBearEmptiesAWildNestButHarmsNeitherNestNorBeesNorHives(GameTestHelper helper) {
		field(helper);
		BlockPos nest = new BlockPos(12, 3, 11);
		BlockPos hive = new BlockPos(6, 2, 6);
		helper.setBlock(nest.above(), Blocks.OAK_LOG);
		helper.setBlock(nest, Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5));
		helper.setBlock(hive, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5));
		BeehiveBlockEntity home = helper.getBlockEntity(nest, BeehiveBlockEntity.class);
		for (int i = 0; i < 3; i++) {
			home.addOccupant(helper.spawn(EntityTypes.BEE, new BlockPos(12, 2, 10)));
		}
		Bear bear = hungry(spawn(helper, ForestAnimals.BEAR, 8.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getBlockState(nest).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "still full"))
				.thenExecuteFor(200, () -> {
					helper.assertBlockPresent(Blocks.BEE_NEST, nest);
					check(helper, helper.getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL) == 5, "robbed somebody's hive");
					List<Bee> bees = helper.getEntities(EntityTypes.BEE, new BlockPos(12, 3, 11), 30);
					check(helper, bees.size() + home.getOccupantCount() == 3, "bees died");
					check(helper, bees.stream().noneMatch(Bee::isAngry), "angry bees");
					check(helper, bear.getHealth() == bear.getMaxHealth() && !bear.isHungry(), "it paid for its honey");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void aBearRearsUpAndLetsYouBackAway(GameTestHelper helper) {
		field(helper);
		Bear bear = fed(spawn(helper, ForestAnimals.BEAR, 5.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		Vec3 far = helper.absoluteVec(new Vec3(22.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, bear.getTarget() == player, "does not mind"))
				.thenExecuteFor(20, () -> check(helper, player.getHealth() == player.getMaxHealth(), "no warning"))
				.thenExecute(() -> player.teleportTo(far.x, far.y, far.z))
				// It roars for 40 ticks and only then decides.
				.thenIdle(30)
				.thenExecuteFor(60, () -> check(helper, bear.getTarget() == null, "hunts someone who backed away"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aTameBearIsAPetThatFightsForItsOwnerInSpikedArmour(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 7.5, 1, 11.5);
		Bear bear = fed(spawn(helper, ForestAnimals.BEAR, 5.5, 1, 11.5));
		use(owner, bear, new ItemStack(BearArmor.ITEM));
		check(helper, !bear.isWearingBodyArmor(), "a wild one was dressed");
		bear.tame(owner);
		bear.setOrderedToSit(false);
		use(owner, bear, new ItemStack(Items.SADDLE));
		use(owner, bear, new ItemStack(Items.CHEST));
		check(helper, bear.isPet() && !bear.isSaddled() && !owner.isPassenger(), "it is a mount");
		use(owner, bear, new ItemStack(BearArmor.ITEM));
		check(helper, bear.isWearingBodyArmor(), "it does not wear the armour");
		bear.setOrderedToSit(false);
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 1, 7));
		LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(9, 1, 15));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					float before = husk.getHealth();
					bear.hurtServer(helper.getLevel(), bear.damageSources().mobAttack(husk), 4);
					check(helper, husk.getHealth() < before, "the spikes did not hurt it");
					check(helper, bear.getMaxHealth() - bear.getHealth() < 4, "the plates stopped nothing");
					owner.setLastHurtByMob(husk);
				})
				.thenWaitUntil(() -> check(helper, !husk.isAlive(), "the husk is still there with " + husk.getHealth()))
				.thenExecute(() -> {
					check(helper, cow.getHealth() == cow.getMaxHealth(), "it struck a cow");
					owner.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 100)
	public void everyWoodHasItsOwnBearAndAnOldSaddleComesBack(GameTestHelper helper) {
		field(helper);
		Map<ResourceKey<Biome>, BearCoat> homes = Map.of(Biomes.TAIGA, BearCoat.BROWN, Biomes.FOREST, BearCoat.BLACK,
				Biomes.WINDSWEPT_FOREST, BearCoat.CINNAMON, Biomes.SNOWY_TAIGA, BearCoat.SPIRIT, Biomes.JUNGLE, BearCoat.SUN,
				Biomes.CHERRY_GROVE, BearCoat.MOON, Biomes.DAPPLED_FOREST, BearCoat.RUST);
		homes.forEach((biome, coat) -> {
			FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(new BlockPos(8, 0, 8)), helper.absolutePos(new BlockPos(14, 6, 14)),
					helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome));
			Bear bear = helper.spawn(ForestAnimals.BEAR, new BlockPos(11, 1, 11), EntitySpawnReason.NATURAL);
			check(helper, bear.coat() == coat, biome.identifier() + " has a " + bear.coat() + " bear");
			check(helper, Math.abs(bear.getScale() - coat.size()) < 0.01, coat + " is " + bear.getScale() + " big");
			check(helper, helper.getLevel().getBiome(bear.blockPosition()).is(AnimalType.biomes("bear")), "no bears in " + biome.identifier());
			bear.discard();
		});
		Bear old = spawn(helper, ForestAnimals.BEAR, 11.5, 1, 11.5);
		old.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		helper.succeedWhen(() -> {
			check(helper, old.getItemBySlot(EquipmentSlot.SADDLE).isEmpty(), "still saddled");
			helper.assertItemEntityPresent(Items.SADDLE);
		});
	}

	/** Red and gold there, and nowhere else. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY)
	public void inTheAutumnWoodsTheyWearAutumn(GameTestHelper helper) {
		field(helper);
		Map<EntityType<? extends WildAnimal>, Set<Integer>> autumn = Map.of(ForestAnimals.DEER, Set.of(Deer.AUTUMN_STAG, Deer.AUTUMN_DOE),
				ForestAnimals.OWL, Set.of(Owl.AUTUMN), ForestAnimals.SQUIRREL, Set.of(Squirrel.AUTUMN), ForestAnimals.DUCK, Set.of(Duck.WOOD));
		for (ResourceKey<Biome> biome : List.of(Biomes.DAPPLED_FOREST, Biomes.FOREST)) {
			FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(new BlockPos(8, 0, 8)), helper.absolutePos(new BlockPos(14, 6, 14)),
					helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome));
			autumn.forEach((type, looks) -> {
				Set<Integer> seen = new HashSet<>();
				for (int i = 0; i < 40; i++) {
					WildAnimal animal = helper.spawn(type, new BlockPos(11, 1, 11), EntitySpawnReason.NATURAL);
					seen.add(animal.variant());
					if (animal instanceof Deer deer) {
						check(helper, deer.isStag() == (deer.variant() == Deer.STAG || deer.variant() == Deer.AUTUMN_STAG), "a stag is no stag");
					}
					animal.discard();
				}
				check(helper, biome == Biomes.DAPPLED_FOREST ? seen.equals(looks) : Collections.disjoint(seen, looks),
						type.getDescriptionId() + " in " + biome.identifier() + " looks like " + seen);
			});
		}
		helper.succeed();
	}

	// ---- Deer ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void theHerdBoundsAwayAndTheFawnLiesStill(GameTestHelper helper) {
		field(helper);
		Deer doe = spawn(helper, ForestAnimals.DEER, 12.5, 1, 11.5);
		// Not on the far side of the doe from the wolf: she would run into it and push it along.
		Deer fawn = spawn(helper, ForestAnimals.DEER, 11, 1, 15.5);
		fawn.setBaby(true);
		Vec3[] lay = {null};
		helper.onEachTick(() -> check(helper, lay[0] == null || fawn.isResting() && fawn.position().distanceTo(lay[0]) < 0.5,
				"the fawn did not lie still: rests " + fawn.isResting() + ", lay at " + lay[0] + ", is at " + fawn.position()));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					fawn.bond().bornTo(doe);
					helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(4, 1, 12));
				})
				.thenWaitUntil(() -> check(helper, fawn.isResting() && fawn.bond().mood() == HerdMood.FLEEING, "the fawn does not hide"))
				.thenExecute(() -> lay[0] = fawn.position())
				.thenWaitUntil(() -> check(helper, doe.distanceTo(fawn) > 7, "the doe has not run"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 6000)
	public void stagsSparWithoutHurtingEachOther(GameTestHelper helper) {
		field(helper);
		Deer one = spawn(helper, ForestAnimals.DEER, 8.5, 1, 11.5);
		Deer other = spawn(helper, ForestAnimals.DEER, 13.5, 1, 11.5);
		Deer doe = spawn(helper, ForestAnimals.DEER, 11.5, 1, 15.5);
		one.setVariant(Deer.STAG);
		other.setVariant(Deer.STAG);
		doe.setVariant(Deer.DOE);
		helper.onEachTick(() -> check(helper, doe.rival() == null, "a doe spars"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, one.rival() == other && other.rival() == one, "no contest"))
				.thenWaitUntil(() -> check(helper, one.rival() == null && other.rival() == null, "still at it"))
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, one.getHealth() == one.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "somebody got hurt");
					int pieces = helper.getEntities(EntityTypes.ITEM, new BlockPos(11, 1, 11), 24).stream()
							.filter(item -> item.getItem().is(Items.BONE)).mapToInt(item -> item.getItem().getCount()).sum();
					check(helper, pieces == 1 || pieces == 2, pieces + " pieces of antler");
				})
				.thenSucceed();
	}

	// ---- Boar ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 6000)
	public void aBoarRootsUpOneFindADayAndSparesFields(GameTestHelper helper) {
		field(helper);
		fill(helper, 10, 0, 8, 14, 0, 14, Blocks.FARMLAND);
		for (BlockPos pos : BlockPos.betweenClosed(10, 0, 8, 14, 0, 14)) {
			helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
			helper.setBlock(pos.above(), Blocks.CARROTS);
		}
		Boar boar = spawn(helper, ForestAnimals.BOAR, 6.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !finds(helper).isEmpty(), "found nothing yet, at " + helper.relativePos(boar.blockPosition()) + " on " + boar.getBlockStateOn() + ", " + boar.getPose() + ", resting " + boar.isResting()))
				.thenExecute(() -> check(helper, finds(helper).size() == 1, "too much at once"))
				.thenExecuteFor(1200, () -> check(helper, finds(helper).size() == 1, "found more the same day"))
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(10, 1, 8));
					helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(14, 1, 14));
					check(helper, boar.isAlive(), "gone");
				})
				.thenSucceed();
	}

	private static List<ItemEntity> finds(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, new BlockPos(15, 1, 11), 32).stream().toList();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void aBoarGuardsItsPigletsWithOneAvoidableCharge(GameTestHelper helper) {
		field(helper);
		Boar sow = spawn(helper, ForestAnimals.BOAR, 5.5, 1, 11.5);
		Boar piglet = spawn(helper, ForestAnimals.BOAR, 12.5, 1, 11.5);
		piglet.setBaby(true);
		piglet.setNoAi(true);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 13.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, sow.getTarget() == player, "does not mind"))
				.thenExecuteFor(20, () -> check(helper, player.getHealth() == player.getMaxHealth(), "no warning"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "missed someone standing still"))
				.thenExecute(() -> {
					check(helper, player.getHealth() >= player.getMaxHealth() - 6, "too hard a blow");
					player.leave();
				})
				.thenSucceed();
	}
}
