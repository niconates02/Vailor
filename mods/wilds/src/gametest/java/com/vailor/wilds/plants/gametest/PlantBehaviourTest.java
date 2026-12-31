package com.vailor.wilds.plants.gametest;

import com.vailor.wilds.plants.infrastructure.FourLeafCloverItem;
import com.vailor.wilds.plants.infrastructure.PickablePlantBlock;
import com.vailor.wilds.plants.infrastructure.Tumbleweed;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** What plants do once they are in the world. */
public final class PlantBehaviourTest {
	/** 32 x 8 x 24. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final BlockPos SPOT = new BlockPos(4, 1, 4);

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static void floor(GameTestHelper helper, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 0, z, block);
			}
		}
	}

	private static boolean survives(GameTestHelper helper, Block plant, Block ground) {
		helper.setBlock(SPOT.below(), ground);
		return plant.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(SPOT));
	}

	private static List<ItemStack> drops(GameTestHelper helper, BlockState state, Item tool) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(SPOT), null, null, new ItemStack(tool));
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static boolean boneMeal(GameTestHelper helper, BlockPos pos) {
		return BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), helper.getLevel(), helper.absolutePos(pos));
	}

	@GameTest(structure = FIELD)
	public void plantsOnlyStandOnTheirOwnGround(GameTestHelper helper) {
		record Home(Block good, Block bad, Block... plants) {
		}
		for (Home home : List.of(
				new Home(Blocks.GRASS_BLOCK, Blocks.SAND, WildsPlants.LAVENDER, WildsPlants.BLUEBELL, WildsPlants.HEATHER,
						WildsPlants.MOTH_ORCHID, WildsPlants.TIGER_ORCHID, WildsPlants.GHOST_PIPE, WildsPlants.FOXGLOVE,
						WildsPlants.FIREWEED, WildsPlants.RED_HOT_POKER, WildsPlants.BIRD_OF_PARADISE, WildsPlants.CLOVER,
						WildsPlants.BRACKEN, WildsPlants.AUTUMN_FERN, WildsPlants.GORSE, WildsPlants.DOG_ROSE, WildsPlants.HYDRANGEA,
						WildsPlants.FLY_AGARIC, WildsPlants.INK_CAP),
				new Home(Blocks.SAND, Blocks.STONE, WildsPlants.DESERT_MARIGOLD, WildsPlants.ALOE, WildsPlants.PRICKLY_PEAR,
						WildsPlants.TUMBLEWEED),
				new Home(Blocks.STONE, Blocks.SAND, WildsPlants.EDELWEISS, WildsPlants.MOSS_CAMPION, WildsPlants.FOXFIRE),
				new Home(Blocks.MUD, Blocks.STONE, WildsPlants.CRANBERRY),
				new Home(Blocks.SNOW_BLOCK, Blocks.STONE, WildsPlants.SNOWDROP))) {
			for (Block plant : home.plants()) {
				String name = BuiltInRegistries.BLOCK.getKey(plant).getPath();
				check(helper, survives(helper, plant, home.good()), name + " died on " + home.good());
				check(helper, !survives(helper, plant, home.bad()), name + " lived on " + home.bad());
				check(helper, !survives(helper, plant, Blocks.AIR), name + " floats in the air");
			}
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void aPlantFallsWhenItsGroundIsDugAway(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(SPOT, WildsPlants.LAVENDER);
		helper.setBlock(SPOT.below(), Blocks.AIR);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, SPOT));
	}

	@GameTest(structure = FIELD)
	public void waterPlantsNeedWater(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(SPOT);
		floor(helper, Blocks.DIRT);
		for (Block floating : List.of(WildsPlants.WATER_LETTUCE, WildsPlants.LOTUS, WildsPlants.DUCKWEED, WildsPlants.SARGASSUM,
				WildsPlants.RED_DRIFTING_LEAVES, WildsPlants.ORANGE_DRIFTING_LEAVES, WildsPlants.YELLOW_DRIFTING_LEAVES)) {
			check(helper, !survives(helper, floating, Blocks.DIRT), floating + " floats on dirt");
			check(helper, survives(helper, floating, Blocks.WATER), floating + " sinks");
		}
		helper.setBlock(SPOT.below(), Blocks.DIRT);
		for (Block cattail : List.of(WildsPlants.CATTAIL, WildsPlants.AUTUMN_CATTAIL)) {
			helper.setBlock(SPOT.below().north(), Blocks.DIRT);
			check(helper, !cattail.defaultBlockState().canSurvive(level, pos), cattail + " grew on dry land");
			helper.setBlock(SPOT.below().north(), Blocks.WATER);
			check(helper, cattail.defaultBlockState().canSurvive(level, pos), cattail + " died on the bank");
		}

		helper.setBlock(SPOT, WildsPlants.PONDWEED);
		check(helper, level.getFluidState(pos).isFull(), "pondweed is not under water");
		helper.setBlock(SPOT.below(), Blocks.AIR);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.WATER, SPOT));
	}

	@GameTest(structure = FIELD)
	public void aCattailKeepsTheWaterItStandsIn(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.CLAY);
		helper.setBlock(SPOT, Blocks.WATER);
		DoublePlantBlock.placeAt(helper.getLevel(), WildsPlants.CATTAIL.defaultBlockState(), helper.absolutePos(SPOT), Block.UPDATE_ALL);
		helper.assertBlockProperty(SPOT, BlockStateProperties.WATERLOGGED, true);
		helper.assertBlockProperty(SPOT.above(), BlockStateProperties.WATERLOGGED, false);
		helper.assertBlockProperty(SPOT.above(), DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void plantsDropWhatTheyShould(GameTestHelper helper) {
		for (Block plant : List.of(WildsPlants.LAVENDER, WildsPlants.GORSE, WildsPlants.MOSS_CAMPION, WildsPlants.LOTUS,
				WildsPlants.INK_CAP, WildsPlants.FOXGLOVE, WildsPlants.CATTAIL, WildsPlants.ALOE,
				WildsPlants.AUTUMN_CATTAIL, WildsPlants.CRANBERRY, WildsPlants.RED_DRIFTING_LEAVES, WildsPlants.ORANGE_DRIFTING_LEAVES,
				WildsPlants.YELLOW_DRIFTING_LEAVES)) {
			check(helper, count(drops(helper, plant.defaultBlockState(), Items.AIR), plant.asItem()) == 1, "no drop from " + plant);
		}
		for (Block plant : List.of(WildsPlants.BRACKEN, WildsPlants.IVY, WildsPlants.HONEYSUCKLE, WildsPlants.SEA_LETTUCE,
				WildsPlants.PONDWEED, WildsPlants.TUMBLEWEED, WildsPlants.AUTUMN_FERN)) {
			check(helper, count(drops(helper, plant.defaultBlockState(), Items.AIR), plant.asItem()) == 0, plant + " needs no shears");
			check(helper, count(drops(helper, plant.defaultBlockState(), Items.SHEARS), plant.asItem()) == 1, "shears failed on " + plant);
		}
		BlockState top = WildsPlants.FOXGLOVE.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		check(helper, drops(helper, top, Items.AIR).isEmpty(), "a tall plant drops twice");
		BlockState ripe = WildsPlants.PRICKLY_PEAR.defaultBlockState().setValue(PickablePlantBlock.RIPE, true);
		check(helper, count(drops(helper, ripe, Items.AIR), WildsPlants.PRICKLY_PEAR_FRUIT) > 0, "the ripe fruit was lost");
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void someCloverHasFourLeaves(GameTestHelper helper) {
		int lucky = 0;
		int plain = 0;
		for (int i = 0; i < 2000; i++) {
			List<ItemStack> drops = drops(helper, WildsPlants.CLOVER.defaultBlockState(), Items.AIR);
			lucky += count(drops, WildsPlants.FOUR_LEAF_CLOVER);
			plain += count(drops, WildsPlants.CLOVER.asItem());
		}
		// One in a hundred: 20 expected. Chance alone breaks these bounds less than once in 100,000 runs.
		check(helper, lucky > 3 && lucky < 45, "found " + lucky + " in 2000");
		check(helper, lucky + plain == 2000, "clover dropped both or nothing");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WildsPlants.FOUR_LEAF_CLOVER));
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.hasEffect(MobEffects.LUCK), "no luck");
		check(helper, player.getEffect(MobEffects.LUCK).getDuration() == FourLeafCloverItem.LUCK_TICKS, "luck is too short");
		check(helper, player.getMainHandItem().isEmpty(), "the clover was not spent");
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void boneMealSpreadsPlants(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		for (Block plant : List.of(WildsPlants.CLOVER, WildsPlants.HYDRANGEA, WildsPlants.INK_CAP, WildsPlants.AUTUMN_FERN)) {
			helper.setBlock(SPOT, plant);
			check(helper, boneMeal(helper, SPOT), "bone meal ignored " + plant);
			long grown = BlockPos.betweenClosedStream(SPOT.offset(-3, 0, -3), SPOT.offset(3, 0, 3))
					.filter(p -> helper.getBlockState(p).is(plant)).count();
			check(helper, grown >= 2, plant + " did not spread");
			BlockPos.betweenClosed(SPOT.offset(-3, 0, -3), SPOT.offset(3, 0, 3)).forEach(p -> helper.setBlock(p, Blocks.AIR));
		}
		DoublePlantBlock.placeAt(helper.getLevel(), WildsPlants.FOXGLOVE.defaultBlockState(), helper.absolutePos(SPOT), Block.UPDATE_ALL);
		check(helper, boneMeal(helper, SPOT), "bone meal ignored foxglove");
		helper.assertItemEntityPresent(WildsPlants.FOXGLOVE.asItem(), SPOT, 2);
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void ripePlantsArePickedAndRipenAgain(GameTestHelper helper) {
		picksAndRipens(helper, WildsPlants.ALOE, WildsPlants.ALOE_LEAF, Blocks.SAND);
	}

	@GameTest(structure = FIELD)
	public void cranberriesArePickedLikeSweetBerriesButDoNotPrick(GameTestHelper helper) {
		helper.setBlock(12, 0, 4, Blocks.GRASS_BLOCK);
		helper.setBlock(12, 1, 4, WildsPlants.CRANBERRY.defaultBlockState().setValue(PickablePlantBlock.RIPE, true));
		Mob walker = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(12, 1, 4));
		helper.onEachTick(() -> {
			walker.setDeltaMovement(helper.getTick() % 2 == 0 ? 0.05 : -0.05, 0, 0);
			check(helper, walker.getHealth() == walker.getMaxHealth(), "the bush pricks");
		});
		ItemStack berries = new ItemStack(WildsPlants.CRANBERRIES);
		check(helper, berries.has(DataComponents.FOOD) && berries.has(DataComponents.COMPOSTABLE), "not edible, or no compost");
		check(helper, berries.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "foods/berry"))), "not listed as a berry");
		picksAndRipens(helper, WildsPlants.CRANBERRY, WildsPlants.CRANBERRIES, Blocks.GRASS_BLOCK);
	}

	/** Swimmers and boats go through leaves on the water, and the leaves stay. */
	@GameTest(structure = FIELD, maxTicks = 200)
	public void aBoatGlidesOverDriftingLeaves(GameTestHelper helper) {
		for (int x = 0; x < 20; x++) {
			for (int z = 2; z < 9; z++) {
				boolean edge = x == 0 || x == 19 || z == 2 || z == 8;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, edge ? Blocks.STONE : Blocks.WATER);
			}
		}
		for (int z = 3; z < 8; z++) {
			helper.setBlock(8, 2, z, WildsPlants.RED_DRIFTING_LEAVES);
			helper.setBlock(9, 2, z, WildsPlants.YELLOW_DRIFTING_LEAVES);
		}
		check(helper, helper.getBlockState(new BlockPos(8, 2, 5)).getCollisionShape(helper.getLevel(), helper.absolutePos(new BlockPos(8, 2, 5))).isEmpty(),
				"the leaves are solid");
		check(helper, !boneMeal(helper, new BlockPos(8, 2, 5)), "dead leaves grew");
		var boat = helper.spawn(EntityTypes.OAK_BOAT, new BlockPos(4, 2, 5));
		int beyond = helper.absolutePos(new BlockPos(13, 2, 5)).getX();
		helper.onEachTick(() -> boat.setDeltaMovement(0.2, boat.getDeltaMovement().y, 0));
		helper.succeedWhen(() -> {
			check(helper, boat.getX() > beyond, "the boat is stuck at " + boat.position());
			for (int z = 3; z < 8; z++) {
				helper.assertBlockPresent(WildsPlants.RED_DRIFTING_LEAVES, new BlockPos(8, 2, z));
				helper.assertBlockPresent(WildsPlants.YELLOW_DRIFTING_LEAVES, new BlockPos(9, 2, z));
			}
		});
	}

	@GameTest(structure = FIELD)
	public void anAutumnFernFollowsTheFern(GameTestHelper helper) {
		BlockState fern = WildsPlants.AUTUMN_FERN.defaultBlockState();
		check(helper, fern.canBeReplaced() == Blocks.FERN.defaultBlockState().canBeReplaced(), "cannot be built over");
		for (var tag : List.of(BlockTags.EDIBLE_FOR_SHEEP, BlockTags.REPLACEABLE, BlockTags.REPLACEABLE_BY_TREES,
				BlockTags.REPLACEABLE_BY_MUSHROOMS, BlockTags.WASHED_AWAY_BY_FLUIDS)) {
			check(helper, fern.is(tag) && Blocks.FERN.defaultBlockState().is(tag), "differs from the fern in " + tag);
		}
		int seeds = 0;
		for (int i = 0; i < 1000; i++) {
			seeds += count(drops(helper, fern, Items.AIR), Items.WHEAT_SEEDS);
		}
		// One in eight: 125 expected.
		check(helper, seeds > 70 && seeds < 190, seeds + " seeds from 1000 ferns");
		helper.succeed();
	}

	private static void picksAndRipens(GameTestHelper helper, Block plant, Item crop, Block ground) {
		floor(helper, ground);
		helper.setBlock(SPOT, plant);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(SPOT, player);
		helper.assertItemEntityNotPresent(crop, SPOT, 2);
		check(helper, boneMeal(helper, SPOT), "bone meal does not ripen " + plant);
		helper.assertBlockProperty(SPOT, PickablePlantBlock.RIPE, true);
		check(helper, !boneMeal(helper, SPOT), "bone meal is wasted on ripe " + plant);
		helper.useBlock(SPOT, player);
		helper.assertItemEntityPresent(crop, SPOT, 2);
		helper.assertBlockProperty(SPOT, PickablePlantBlock.RIPE, false);
		helper.setBlock(SPOT.above(2), Blocks.GLOWSTONE);
		helper.startSequence().thenIdle(5).thenExecute(() -> {
			for (int i = 0; i < 300 && !helper.getBlockState(SPOT).getValue(PickablePlantBlock.RIPE); i++) {
				helper.randomTick(SPOT);
			}
			helper.assertBlockProperty(SPOT, PickablePlantBlock.RIPE, true);
		}).thenSucceed();
	}

	@GameTest(structure = FIELD)
	public void aloeTreatsBurnsAndNothingElse(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WildsPlants.ALOE_LEAF, 3));
		ServerLevel level = helper.getLevel();

		player.hurtServer(level, level.damageSources().cactus(), 2);
		player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
		check(helper, !player.hasEffect(MobEffects.REGENERATION) && player.getMainHandItem().getCount() == 3,
				"aloe was spent on a prick");

		player.igniteForSeconds(8);
		player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
		check(helper, !player.isOnFire(), "still burning");
		check(helper, player.hasEffect(MobEffects.REGENERATION), "the burn does not heal");
		check(helper, player.getMainHandItem().getCount() == 2, "the leaf was not spent");

		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SPOT);
		pig.hurtServer(level, level.damageSources().lava(), 2);
		player.getMainHandItem().interactLivingEntity(player, pig, InteractionHand.MAIN_HAND);
		check(helper, pig.hasEffect(MobEffects.REGENERATION), "a burned animal cannot be treated");
		helper.succeed();
	}

	private static <T extends Mob> T walkThroughGorse(GameTestHelper helper, EntityType<T> type, int z) {
		for (int x = 0; x < 14; x++) {
			helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
			helper.setBlock(x, 1, z - 1, Blocks.GLASS);
			helper.setBlock(x, 1, z + 1, Blocks.GLASS);
		}
		for (int x = 4; x < 9; x++) {
			helper.setBlock(x, 1, z, WildsPlants.GORSE);
		}
		T walker = helper.spawnWithNoFreeWill(type, new BlockPos(1, 1, z));
		helper.onEachTick(() -> walker.setDeltaMovement(0.2, walker.getDeltaMovement().y, 0));
		return walker;
	}

	@GameTest(structure = FIELD, maxTicks = 200)
	public void gorsePricksUncoveredLegs(GameTestHelper helper) {
		Mob bare = walkThroughGorse(helper, EntityTypes.HUSK, 3);
		Mob covered = walkThroughGorse(helper, EntityTypes.HUSK, 8);
		covered.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
		Mob pig = walkThroughGorse(helper, EntityTypes.PIG, 13);
		int beyond = helper.absolutePos(new BlockPos(10, 1, 3)).getX();
		helper.succeedWhen(() -> {
			check(helper, bare.getX() > beyond && covered.getX() > beyond && pig.getX() > beyond, "still walking");
			check(helper, bare.getHealth() < bare.getMaxHealth(), "gorse did not prick");
			check(helper, covered.getHealth() == covered.getMaxHealth(), "leggings did not help");
			check(helper, pig.getHealth() == pig.getMaxHealth(), "gorse hurt a pig");
		});
	}

	/** A walled yard of sand, so nothing rolls into the next test. */
	private static void yard(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 24; z++) {
				helper.setBlock(x, 0, z, Blocks.SAND);
				if (x == 0 || z == 0 || x == 23 || z == 23) {
					for (int y = 1; y < 5; y++) {
						helper.setBlock(x, y, z, Blocks.GLASS);
					}
				}
			}
		}
	}

	/** Left alone, the test world's weather changes by itself, and rain holds a tumbleweed down. */
	@GameTest(structure = FIELD, environment = "vailor_wilds_test:clear", maxTicks = 700, skyAccess = true, padding = 16)
	public void aTumbleweedRollsAndSettles(GameTestHelper helper) {
		yard(helper);
		BlockPos start = new BlockPos(12, 1, 12);
		helper.setBlock(start, WildsPlants.TUMBLEWEED);
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.randomTick(start);
					helper.assertEntityPresent(WildsPlants.ROLLING_TUMBLEWEED);
				})
				.thenExecute(() -> helper.assertBlockPresent(Blocks.AIR, start))
				.thenWaitUntil(() -> helper.assertEntityNotPresent(WildsPlants.ROLLING_TUMBLEWEED))
				.thenExecute(() -> {
					BlockPos end = BlockPos.betweenClosedStream(new BlockPos(1, 1, 1), new BlockPos(22, 4, 22))
							.filter(p -> helper.getBlockState(p).is(WildsPlants.TUMBLEWEED)).map(BlockPos::immutable)
							.findFirst().orElseThrow(() -> helper.assertionException(Component.literal("it vanished")));
					check(helper, end.distManhattan(start) >= 5, "it only rolled to " + end);
				}).thenSucceed();
	}

	@GameTest(structure = FIELD, environment = "vailor_wilds_test:rain", maxTicks = 200, skyAccess = true)
	public void rainHoldsATumbleweedDown(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.SAND);
		helper.setBlock(SPOT, WildsPlants.TUMBLEWEED);
		helper.startSequence().thenWaitUntil(() -> check(helper, helper.getLevel().isRaining(), "no rain")).thenExecute(() -> {
			for (int i = 0; i < 20; i++) {
				helper.randomTick(SPOT);
			}
			helper.assertBlockPresent(WildsPlants.TUMBLEWEED, SPOT);
		}).thenSucceed();
	}

	@GameTest(structure = FIELD)
	public void aShelteredTumbleweedStaysPut(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.SAND);
		helper.setBlock(SPOT, WildsPlants.TUMBLEWEED);
		helper.setBlock(SPOT.above(3), Blocks.STONE);
		// The roof only casts its shadow once the light has been worked out.
		helper.startSequence().thenIdle(20).thenExecute(() -> {
			for (int i = 0; i < 20; i++) {
				helper.randomTick(SPOT);
			}
			helper.assertBlockPresent(WildsPlants.TUMBLEWEED, SPOT);
			helper.assertEntityNotPresent(WildsPlants.ROLLING_TUMBLEWEED);
		}).thenSucceed();
	}

	@GameTest(structure = FIELD, maxTicks = 100)
	public void aRollingTumbleweedIsSavedAndBreaksWhenHit(GameTestHelper helper) {
		floor(helper, Blocks.SAND);
		Tumbleweed rolling = helper.spawn(WildsPlants.ROLLING_TUMBLEWEED, SPOT);
		helper.startSequence().thenIdle(10).thenExecute(() -> {
			var registries = helper.getLevel().registryAccess();
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
			rolling.saveWithoutId(output);
			Tumbleweed loaded = WildsPlants.ROLLING_TUMBLEWEED.create(helper.getLevel(), EntitySpawnReason.LOAD);
			loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
			check(helper, rolling.ticksRolling() >= 9 && loaded.ticksRolling() == rolling.ticksRolling(), "the journey was forgotten");
			rolling.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1);
			check(helper, rolling.isRemoved(), "it cannot be broken");
			helper.assertItemEntityPresent(Items.STICK);
		}).thenSucceed();
	}

	@GameTest(structure = FIELD)
	public void flowersGoInPots(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		for (Block plant : List.of(WildsPlants.LAVENDER, WildsPlants.ALOE, WildsPlants.FLY_AGARIC, WildsPlants.HYDRANGEA, WildsPlants.AUTUMN_FERN)) {
			helper.setBlock(SPOT, Blocks.FLOWER_POT);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(plant));
			helper.useBlock(SPOT, player);
			String name = BuiltInRegistries.BLOCK.getKey(plant).withPrefix("potted_").toString();
			String found = BuiltInRegistries.BLOCK.getKey(helper.getBlockState(SPOT).getBlock()).toString();
			check(helper, found.equals(name), "expected " + name + " but found " + found);
			check(helper, count(drops(helper, helper.getBlockState(SPOT), Items.AIR), plant.asItem()) == 1, "the pot ate " + name);
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void ivyHoldsOnToWalls(GameTestHelper helper) {
		helper.setBlock(SPOT.relative(Direction.NORTH), Blocks.STONE);
		helper.setBlock(SPOT, WildsPlants.IVY.defaultBlockState().setValue(BlockStateProperties.NORTH, true));
		helper.assertBlockPresent(WildsPlants.IVY, SPOT);
		helper.setBlock(SPOT.relative(Direction.NORTH), Blocks.AIR);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, SPOT));
	}
}
