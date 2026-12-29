package com.vailor.wilds.plants.gametest;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.plants.infrastructure.WildWood;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import com.vailor.wilds.plants.infrastructure.WildsTrees;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** The trees: how they grow, how they look, and that their wood is ordinary wood. */
public final class TreeTest {
	/** 32 x 8 x 24. Trees are taller, so these tests leave the sky open. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final BlockPos FOOT = new BlockPos(14, 1, 11);
	private static final int REACH = 9;
	private static final int TALLEST = 18;

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static void ground(GameTestHelper helper, Block block) {
		for (int x = 0; x < 32; x++) {
			for (int z = 0; z < 24; z++) {
				helper.setBlock(new BlockPos(x, 0, z), block, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static List<BlockPos> find(GameTestHelper helper, Block block) {
		return BlockPos.betweenClosedStream(FOOT.offset(-REACH, 0, -REACH), FOOT.offset(REACH, TALLEST, REACH))
				.filter(p -> helper.getBlockState(p).is(block)).map(BlockPos::immutable).toList();
	}

	private static void growFromSaplings(GameTestHelper helper, WildWood wood, int side) {
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				helper.setBlock(FOOT.offset(x, 0, z), wood.sapling());
			}
		}
		for (int i = 0; i < 200 && helper.getBlockState(FOOT).is(wood.sapling()); i++) {
			BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), helper.getLevel(), helper.absolutePos(FOOT));
		}
		check(helper, helper.getBlockState(FOOT).is(wood.log()), wood.name() + " did not grow");
	}

	private static void checkLeavesHoldOn(GameTestHelper helper, WildWood wood, int fewest) {
		List<BlockPos> leaves = find(helper, wood.leaves());
		check(helper, leaves.size() >= fewest, wood.name() + " has only " + leaves.size() + " leaves");
		for (BlockPos leaf : leaves) {
			check(helper, helper.getBlockState(leaf).getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE,
					wood.name() + " would shed the leaf at " + leaf.subtract(FOOT));
		}
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 12)
	public void willowsHangTheirLeaves(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		growFromSaplings(helper, WildsTrees.WILLOW, 1);
		checkLeavesHoldOn(helper, WildsTrees.WILLOW, 50);
		int fork = find(helper, WildsTrees.WILLOW.log()).stream().mapToInt(BlockPos::getY).max().orElseThrow();
		int lowest = find(helper, WildsTrees.WILLOW.leaves()).stream().mapToInt(BlockPos::getY).min().orElseThrow();
		check(helper, fork - lowest >= 3, "the leaves only hang " + (fork - lowest));
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 12)
	public void palmsLeanOverSand(GameTestHelper helper) {
		ground(helper, Blocks.SAND);
		check(helper, !WildsTrees.WILLOW.sapling().defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(FOOT)),
				"a willow took root in sand");
		growFromSaplings(helper, WildsTrees.PALM, 1);
		checkLeavesHoldOn(helper, WildsTrees.PALM, 30);
		helper.assertBlockPresent(Blocks.SAND, FOOT.below());
		BlockPos top = find(helper, WildsTrees.PALM.log()).stream().max((a, b) -> Integer.compare(a.getY(), b.getY())).orElseThrow();
		check(helper, top.getX() != FOOT.getX() || top.getZ() != FOOT.getZ(), "the palm stands straight");
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 12)
	public void baobabsNeedFourSaplingsAndGrowFat(GameTestHelper helper) {
		ground(helper, Blocks.GRASS_BLOCK);
		helper.setBlock(FOOT, WildsTrees.BAOBAB.sapling());
		for (int i = 0; i < 60; i++) {
			BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), helper.getLevel(), helper.absolutePos(FOOT));
		}
		helper.assertBlockPresent(WildsTrees.BAOBAB.sapling(), FOOT);
		growFromSaplings(helper, WildsTrees.BAOBAB, 2);
		checkLeavesHoldOn(helper, WildsTrees.BAOBAB, 40);
		Map<Integer, Long> layers = find(helper, WildsTrees.BAOBAB.log()).stream()
				.collect(Collectors.groupingBy(BlockPos::getY, Collectors.counting()));
		check(helper, layers.get(2) == 12, "the trunk is " + layers.get(2) + " blocks thick");
		helper.succeed();
	}

	@GameTest(structure = FIELD, skyAccess = true, padding = 16)
	public void treesAreGeneratedInTheWild(GameTestHelper helper) {
		var level = helper.getLevel();
		RandomSource random = RandomSource.create(26);
		for (WildWood wood : WildsTrees.ALL) {
			ground(helper, wood == WildsTrees.PALM ? Blocks.SAND : Blocks.GRASS_BLOCK);
			PlacedFeature full = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
					.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, wood.name()))).value();
			PlacedFeature here = new PlacedFeature(full.feature(),
					full.placement().stream().filter(p -> !(p instanceof BiomeFilter)).toList());
			boolean grown = false;
			for (int i = 0; i < 300 && !grown; i++) {
				grown = here.place(level, level.getChunkSource().getGenerator(), random, helper.absolutePos(new BlockPos(8, 1, 4)));
			}
			check(helper, grown, wood.name() + " never grew");
			BlockPos.betweenClosed(new BlockPos(-8, 1, -8), new BlockPos(40, TALLEST, 32)).forEach(p -> {
				if (helper.getBlockState(p).is(wood.leaves()) || helper.getBlockState(p).is(wood.log())) {
					helper.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			});
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, maxTicks = 200)
	public void leavesFallWhenTheTreeIsCut(GameTestHelper helper) {
		BlockPos leaf = FOOT.above();
		helper.setBlock(FOOT, WildsTrees.WILLOW.log());
		helper.setBlock(leaf, WildsTrees.WILLOW.leaves().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
		helper.startSequence().thenIdle(5).thenExecute(() -> {
			helper.randomTick(leaf);
			helper.assertBlockPresent(WildsTrees.WILLOW.leaves(), leaf);
			helper.setBlock(FOOT, Blocks.AIR);
		}).thenIdle(20).thenExecute(() -> {
			helper.randomTick(leaf);
			helper.assertBlockPresent(Blocks.AIR, leaf);
		}).thenSucceed();
	}

	private static ItemStack craft(GameTestHelper helper, int width, int height, Item... items) {
		List<ItemStack> grid = new ArrayList<>();
		for (Item item : items) {
			grid.add(new ItemStack(item));
		}
		CraftingInput input = CraftingInput.of(width, height, grid);
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static void checkMade(GameTestHelper helper, ItemStack made, Block expected, int count) {
		check(helper, made.is(expected.asItem()) && made.getCount() == count,
				"expected " + count + " " + BuiltInRegistries.BLOCK.getKey(expected) + " but made " + made);
	}

	@GameTest
	public void woodCanBeBuiltWith(GameTestHelper helper) {
		Item air = Items.AIR;
		Item stick = Items.STICK;
		for (WildWood wood : WildsTrees.ALL) {
			Item p = wood.planks().asItem();
			Item log = wood.log().asItem();
			for (Block source : List.of(wood.log(), wood.wood(), wood.strippedLog(), wood.strippedWood())) {
				checkMade(helper, craft(helper, 1, 1, source.asItem()), wood.planks(), 4);
			}
			checkMade(helper, craft(helper, 2, 2, log, log, log, log), wood.wood(), 3);
			checkMade(helper, craft(helper, 3, 3, p, air, air, p, p, air, p, p, p), wood.stairs(), 4);
			checkMade(helper, craft(helper, 3, 1, p, p, p), wood.slab(), 6);
			checkMade(helper, craft(helper, 3, 2, p, stick, p, p, stick, p), wood.fence(), 3);
			checkMade(helper, craft(helper, 3, 2, stick, p, stick, stick, p, stick), wood.fenceGate(), 1);
			checkMade(helper, craft(helper, 2, 3, p, p, p, p, p, p), wood.door(), 3);
			checkMade(helper, craft(helper, 3, 2, p, p, p, p, p, p), wood.trapdoor(), 2);
			checkMade(helper, craft(helper, 2, 1, p, p), wood.pressurePlate(), 1);
			checkMade(helper, craft(helper, 1, 1, p), wood.button(), 1);
			checkMade(helper, craft(helper, 3, 3, p, p, p, p, p, p, air, stick, air), wood.signs().standing(), 3);
			Item bare = wood.strippedLog().asItem();
			Item chain = Items.IRON_CHAIN;
			checkMade(helper, craft(helper, 3, 3, chain, air, chain, bare, bare, bare, bare, bare, bare), wood.signs().hanging(), 6);
			checkMade(helper, craft(helper, 3, 3, bare, bare, bare, air, air, air, bare, bare, bare), wood.shelf(), 6);
			Item boat = wood.boats().boatItem();
			check(helper, craft(helper, 3, 2, p, air, p, p, p, p).is(boat), "no boat from " + wood.name());
			check(helper, craft(helper, 2, 1, Items.CHEST, boat).is(wood.boats().chestBoatItem()), "no chest boat from " + wood.name());
			check(helper, craft(helper, 2, 2, p, p, p, p).is(Items.CRAFTING_TABLE), "no crafting table from " + wood.name());
		}
		helper.succeed();
	}

	@GameTest
	public void woodBehavesLikeWood(GameTestHelper helper) {
		for (WildWood wood : WildsTrees.ALL) {
			String name = wood.name();
			for (Block block : List.of(wood.log(), wood.wood(), wood.strippedLog(), wood.strippedWood(), wood.planks(),
					wood.stairs(), wood.slab(), wood.fence(), wood.fenceGate(), wood.leaves(), wood.shelf())) {
				check(helper, FlammableBlockRegistry.getDefaultInstance().get(block).getBurnOdds() > 0, block + " does not burn");
			}
			for (Block block : List.of(wood.log(), wood.planks(), wood.stairs(), wood.slab(), wood.fence(), wood.fenceGate(),
					wood.door(), wood.trapdoor(), wood.pressurePlate(), wood.button(), wood.shelf())) {
				check(helper, block.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "an axe is no use on " + block);
			}
			check(helper, wood.leaves().defaultBlockState().is(BlockTags.LEAVES), name + " leaves are not leaves");
			check(helper, wood.log().defaultBlockState().is(BlockTags.LOGS), name + " logs hold up no leaves");
			check(helper, new ItemStack(wood.log()).is(ItemTags.LOGS_THAT_BURN), name + " makes no charcoal");
			check(helper, new ItemStack(wood.planks()).is(ItemTags.PLANKS), name + " planks make no sticks");

			helper.setBlock(BlockPos.ZERO, wood.log());
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
			helper.useBlock(BlockPos.ZERO, player);
			helper.assertBlockPresent(wood.strippedLog(), BlockPos.ZERO);
			helper.setBlock(BlockPos.ZERO, wood.door());
			helper.useBlock(BlockPos.ZERO, player);
			check(helper, helper.getBlockState(BlockPos.ZERO).getValue(DoorBlock.OPEN), name + " door is stuck");
			helper.setBlock(BlockPos.ZERO, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void signsCanBeWrittenOn(GameTestHelper helper) {
		helper.setBlock(BlockPos.ZERO, Blocks.STONE);
		BlockPos sign = BlockPos.ZERO.above();
		for (WildWood wood : WildsTrees.ALL) {
			for (Block block : wood.signs().blocks()) {
				helper.setBlock(sign, Blocks.AIR);
				helper.setBlock(sign, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				SignBlockEntity written = helper.getBlockEntity(sign, SignBlockEntity.class);
				check(helper, written.getType().isValid(block.defaultBlockState()), block + " would lose its text");
				check(helper, Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(sign), written, null, ItemStack.EMPTY)
						.stream().anyMatch(drop -> drop.is(block.asItem())), block + " drops nothing");
			}
		}
		helper.setBlock(sign, Blocks.AIR);
		helper.succeed();
	}

	@GameTest
	public void shelvesHoldThreeItems(GameTestHelper helper) {
		BlockPos spot = BlockPos.ZERO.above();
		BlockPos at = helper.absolutePos(spot);
		for (WildWood wood : WildsTrees.ALL) {
			// The same words a player would type to set out a filled shelf.
			helper.getLevel().getServer().getCommands().performPrefixedCommand(
					helper.getLevel().getServer().createCommandSourceStack().withLevel(helper.getLevel()),
					"setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " vailor_wilds:" + wood.name()
							+ "_shelf[facing=south]{Items:[{Slot:0b,id:\"minecraft:apple\",count:1},"
							+ "{Slot:1b,id:\"minecraft:clock\",count:1},{Slot:2b,id:\"minecraft:bread\",count:1}]}");
			helper.assertBlockPresent(wood.shelf(), spot);
			ShelfBlockEntity shelf = helper.getBlockEntity(spot, ShelfBlockEntity.class);
			check(helper, shelf.getType().isValid(wood.shelf().defaultBlockState()), wood.name() + " shelf would lose its items");
			check(helper, shelf.getItem(0).is(Items.APPLE) && shelf.getItem(1).is(Items.CLOCK) && shelf.getItem(2).is(Items.BREAD),
					wood.name() + " shelf is not filled");

			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			helper.useBlock(spot, player, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0, -0.3), Direction.SOUTH, at, false));
			check(helper, shelf.getItem(1).is(Items.STICK) && player.getMainHandItem().is(Items.CLOCK),
					wood.name() + " shelf does not swap items");

			helper.setBlock(spot.below(), Blocks.REDSTONE_BLOCK);
			check(helper, helper.getBlockState(spot).getValue(ShelfBlock.POWERED), wood.name() + " shelf ignores redstone");
			check(helper, wood.shelf().defaultBlockState().is(BlockTags.WOODEN_SHELVES), wood.name() + " shelves do not join up");
			helper.setBlock(spot.below(), Blocks.AIR);
			helper.destroyBlock(spot);
			helper.assertItemEntityPresent(Items.APPLE);
		}
		helper.killAllEntities();
		helper.succeed();
	}

	@GameTest
	public void boatsBreakIntoTheirOwnItem(GameTestHelper helper) {
		for (WildWood wood : WildsTrees.ALL) {
			for (var type : List.of(wood.boats().boat(), wood.boats().chestBoat())) {
				AbstractBoat boat = helper.spawn(type, BlockPos.ZERO.above());
				Item expected = type == wood.boats().boat() ? wood.boats().boatItem() : wood.boats().chestBoatItem();
				check(helper, boat.getPickResult().is(expected), type + " is not made of its own wood");
				boat.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 100);
				check(helper, boat.isRemoved(), type + " cannot be broken");
				helper.assertItemEntityPresent(expected);
			}
		}
		helper.killAllEntities();
		helper.succeed();
	}

	@GameTest
	public void wildPlantsShareOneCreativeTab(GameTestHelper helper) {
		for (WildWood wood : WildsTrees.ALL) {
			for (Block block : wood.blocks()) {
				check(helper, WildsPlants.inTab(block.asItem()), block + " is in no creative tab");
			}
		}
		WildsPlants.natural().forEach(plant -> check(helper, WildsPlants.inTab(plant.asItem()), plant + " is in no creative tab"));
		helper.succeed();
	}
}
