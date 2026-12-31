package com.vailor.wilds.reef.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.wilds.WildsMod;
import com.vailor.wilds.reef.domain.ClamCycle;
import com.vailor.wilds.reef.infrastructure.GiantClamBlock;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import com.vailor.wilds.reef.infrastructure.SeaAnemoneBlock;
import com.vailor.wilds.reef.infrastructure.StarfishBlock;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** How the things of the reef behave once they are in the world. */
public final class ReefTest {
	/** 32 x 8 x 24. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final BlockPos SPOT = new BlockPos(4, 1, 4);

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static List<Block> all() {
		List<Block> blocks = new ArrayList<>(ReefContent.ANEMONES);
		blocks.addAll(ReefContent.STARFISH);
		blocks.addAll(ReefContent.SHELLS);
		blocks.add(ReefContent.GIANT_CLAM);
		blocks.add(ReefContent.PEARL_LAMP);
		return blocks;
	}

	private static String name(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).getPath();
	}

	/** A walled basin, one block deep, around the spot. */
	private static void basin(GameTestHelper helper) {
		for (int x = 1; x < 8; x++) {
			for (int z = 1; z < 8; z++) {
				boolean edge = x == 1 || x == 7 || z == 1 || z == 7;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, edge ? Blocks.STONE : Blocks.WATER);
			}
		}
	}

	private static BlockState clam(boolean open, boolean pearl) {
		return ReefContent.GIANT_CLAM.defaultBlockState().setValue(GiantClamBlock.OPEN, open).setValue(GiantClamBlock.PEARL, pearl);
	}

	private static int pearls(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(ReefContent.PEARL))
				.mapToInt(ItemStack::getCount).sum();
	}

	private static JsonObject asset(GameTestHelper helper, String path) {
		try (InputStream in = WildsMod.class.getResourceAsStream("/assets/" + WildsMod.MOD_ID + "/" + path)) {
			check(helper, in != null, "missing " + path);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void follow(GameTestHelper helper, JsonElement json, String from) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(e -> follow(helper, e, from));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				JsonElement value = entry.getValue();
				boolean ours = value.isJsonPrimitive() && value.getAsString().startsWith(WildsMod.MOD_ID + ":");
				if (!ours) {
					follow(helper, value, from);
					return;
				}
				String path = value.getAsString().substring(WildsMod.MOD_ID.length() + 1);
				if (entry.getKey().equals("model") || entry.getKey().equals("parent")) {
					follow(helper, asset(helper, "models/" + path + ".json"), path);
				} else {
					check(helper, WildsMod.class.getResource("/assets/" + WildsMod.MOD_ID + "/textures/" + path + ".png") != null,
							from + " wants missing texture " + path);
				}
			});
		}
	}

	@GameTest
	public void everythingHasALookANameAndDrops(GameTestHelper helper) {
		JsonObject names = asset(helper, "lang/en_us.json");
		for (Block block : all()) {
			follow(helper, asset(helper, "blockstates/" + name(block) + ".json"), name(block));
			follow(helper, asset(helper, "items/" + name(block) + ".json"), name(block));
			check(helper, names.has(block.getDescriptionId()), "no name for " + name(block));
			LootTable drops = helper.getLevel().getServer().reloadableRegistries().getLootTable(block.getLootTable().orElseThrow());
			check(helper, drops != LootTable.EMPTY, "no drops for " + name(block));
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				List<ItemStack> dropped = Block.getDrops(state, helper.getLevel(), helper.absolutePos(SPOT), null, null, ItemStack.EMPTY);
				check(helper, dropped.size() == 1 && dropped.getFirst().is(block.asItem()) && dropped.getFirst().getCount() == 1,
						state + " drops " + dropped);
			}
		}
		follow(helper, asset(helper, "items/pearl.json"), "pearl");
		check(helper, names.has(ReefContent.PEARL.getDescriptionId()), "no name for the pearl");
		helper.succeed();
	}

	private static void put(GameTestHelper helper, Player player, Block block, BlockPos clicked, Direction face) {
		ItemStack stack = new ItemStack(block);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		helper.placeAt(player, stack, clicked, face);
	}

	@GameTest(structure = FIELD)
	public void waterStaysWhereItWas(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos dry = new BlockPos(12, 1, 4);
		for (Block block : all()) {
			basin(helper);
			helper.setBlock(dry.below(), Blocks.STONE);
			put(helper, player, block, SPOT.below(), Direction.UP);
			put(helper, player, block, dry.below(), Direction.UP);
			helper.assertBlockPresent(block, SPOT);
			helper.assertBlockPresent(block, dry);
			helper.assertBlockProperty(SPOT, BlockStateProperties.WATERLOGGED, true);
			helper.assertBlockProperty(dry, BlockStateProperties.WATERLOGGED, false);

			// A bucket takes the water and leaves the block, and can bring it back.
			BlockPos wet = helper.absolutePos(SPOT);
			ItemStack bucket = ((BucketPickup) block).pickupBlock(null, helper.getLevel(), wet, helper.getBlockState(SPOT));
			check(helper, bucket.is(Items.WATER_BUCKET), "no water in the bucket from " + name(block));
			helper.assertBlockProperty(SPOT, BlockStateProperties.WATERLOGGED, false);

			helper.setBlock(SPOT, helper.getBlockState(SPOT).setValue(BlockStateProperties.WATERLOGGED, true));
			helper.getLevel().destroyBlock(wet, false);
			helper.assertBlockPresent(Blocks.WATER, SPOT);
			helper.setBlock(dry, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void nothingHangsWithoutAHold(GameTestHelper helper) {
		basin(helper);
		for (Block block : all()) {
			helper.setBlock(SPOT.below(), Blocks.STONE);
			helper.setBlock(SPOT, block.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
			helper.setBlock(SPOT.below(), Blocks.WATER);
			helper.assertBlockPresent(Blocks.WATER, SPOT);
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos middle = new BlockPos(14, 3, 10);
		helper.setBlock(middle, Blocks.STONE);
		for (Block star : ReefContent.STARFISH) {
			for (Direction face : Direction.values()) {
				BlockPos pos = middle.relative(face);
				put(helper, player, star, middle, face);
				helper.assertBlockPresent(star, pos);
				helper.assertBlockProperty(pos, StarfishBlock.FACING, face);
			}
			helper.setBlock(middle, Blocks.AIR);
			for (Direction face : Direction.values()) {
				helper.assertBlockPresent(Blocks.AIR, middle.relative(face));
			}
			helper.setBlock(middle, Blocks.STONE);
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD)
	public void anEmptyHandPicksUpFinds(GameTestHelper helper) {
		basin(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		List<Block> finds = new ArrayList<>(ReefContent.STARFISH);
		finds.addAll(ReefContent.SHELLS);
		for (Block find : finds) {
			helper.setBlock(SPOT, find);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			helper.useBlock(SPOT, player);
			helper.assertBlockPresent(find, SPOT);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			helper.useBlock(SPOT, player);
			helper.assertBlockPresent(Blocks.WATER, SPOT);
			check(helper, player.getMainHandItem().is(find.asItem()) && player.getMainHandItem().getCount() == 1, "holding " + player.getMainHandItem());
		}
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "a second one fell to the ground");
		helper.succeed();
	}

	@GameTest(structure = FIELD, maxTicks = 300)
	public void anAnemoneDrawsInAndHurtsNobody(GameTestHelper helper) {
		basin(helper);
		helper.setBlock(SPOT, ReefContent.PINK_SEA_ANEMONE);
		var fish = helper.spawnWithNoFreeWill(EntityTypes.TROPICAL_FISH, SPOT);
		var diver = helper.makeMockServerPlayerInLevel();
		diver.setGameMode(GameType.SURVIVAL);
		helper.startSequence().thenIdle(20).thenExecute(() -> {
			helper.assertBlockProperty(SPOT, SeaAnemoneBlock.OPEN, true);
			check(helper, fish.getHealth() == fish.getMaxHealth(), "it stung a fish");
			BlockState state = helper.getBlockState(SPOT);
			state.entityInside(helper.getLevel(), helper.absolutePos(SPOT), diver, InsideBlockEffectApplier.NOOP, true);
			helper.assertBlockProperty(SPOT, SeaAnemoneBlock.OPEN, false);
			check(helper, diver.getHealth() == diver.getMaxHealth(), "it stung a player");
			diver.connection.disconnect(Component.literal("done"));
		}).thenWaitUntil(() -> helper.assertBlockProperty(SPOT, SeaAnemoneBlock.OPEN, true)).thenSucceed();
	}

	@GameTest(structure = FIELD, maxTicks = 1000)
	public void aClamOpensAndShutsByItself(GameTestHelper helper) {
		basin(helper);
		helper.setBlock(SPOT, ReefContent.GIANT_CLAM);
		BlockPos dry = new BlockPos(12, 1, 4);
		helper.setBlock(dry.below(), Blocks.STONE);
		helper.setBlock(dry, clam(false, false).setValue(GiantClamBlock.WATERLOGGED, false));
		long[] opened = new long[1];
		helper.onEachTick(() -> helper.assertBlockProperty(dry, GiantClamBlock.OPEN, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, true))
				.thenExecute(() -> {
					opened[0] = helper.getTick();
					check(helper, opened[0] >= ClamCycle.SHORTEST_SHUT - 2, "open after " + opened[0]);
				})
				.thenWaitUntil(() -> helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, false))
				.thenExecute(() -> check(helper, helper.getTick() - opened[0] >= ClamCycle.SHORTEST_OPEN - 2, "shut too soon"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, maxTicks = 60)
	public void anOpenClamLeftDryShuts(GameTestHelper helper) {
		basin(helper);
		helper.setBlock(SPOT, ReefContent.GIANT_CLAM);
		helper.setBlock(SPOT, clam(true, true));
		((BucketPickup) ReefContent.GIANT_CLAM).pickupBlock(null, helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
		helper.succeedWhen(() -> helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, false));
	}

	@GameTest(structure = FIELD)
	public void onePearlIsTakenOnce(GameTestHelper helper) {
		basin(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(SPOT, clam(false, true));
		helper.useBlock(SPOT, player);
		check(helper, pearls(helper) == 0, "a shut clam gave its pearl");
		helper.setBlock(SPOT, clam(true, true));
		for (int i = 0; i < 5; i++) {
			helper.useBlock(SPOT, player);
		}
		helper.assertBlockProperty(SPOT, GiantClamBlock.PEARL, false);
		helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, false);
		helper.tickBlock(SPOT);
		helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, true);
		helper.useBlock(SPOT, player);
		check(helper, pearls(helper) == 1, pearls(helper) + " pearls from one clam");
		helper.succeed();
	}

	@GameTest(structure = FIELD, maxTicks = 100)
	public void aBrokenOrPushedClamGivesNoPearl(GameTestHelper helper) {
		basin(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(SPOT, clam(true, true));
		helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true, player);
		put(helper, player, ReefContent.GIANT_CLAM, SPOT.below(), Direction.UP);
		helper.assertBlockProperty(SPOT, GiantClamBlock.PEARL, false);

		BlockPos piston = new BlockPos(12, 1, 10);
		BlockPos pushed = piston.east();
		helper.setBlock(pushed.below(), Blocks.STONE);
		helper.setBlock(pushed, clam(true, true));
		helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK);
		helper.startSequence().thenIdle(10).thenExecute(() -> {
			check(helper, !helper.getBlockState(pushed).is(ReefContent.GIANT_CLAM), "the piston did not break it");
			check(helper, !helper.getBlockState(pushed.east()).is(ReefContent.GIANT_CLAM), "the piston moved it");
			check(helper, pearls(helper) == 0, "a broken clam gave a pearl");
			int clams = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
					.filter(s -> s.is(ReefContent.GIANT_CLAM.asItem())).mapToInt(ItemStack::getCount).sum();
			check(helper, clams == 2, clams + " clams dropped, not one from each");
		}).thenSucceed();
	}

	@GameTest(structure = FIELD)
	public void pearlsGrowSlowlyAndOnlyUnderWater(GameTestHelper helper) {
		basin(helper);
		BlockPos dry = new BlockPos(12, 1, 4);
		helper.setBlock(dry.below(), Blocks.STONE);
		helper.setBlock(dry, clam(false, false).setValue(GiantClamBlock.WATERLOGGED, false));
		int chances = 0;
		int grown = 60;
		for (int i = 0; i < grown; i++) {
			helper.setBlock(SPOT, clam(false, false));
			do {
				helper.randomTick(SPOT);
				chances++;
			} while (!helper.getBlockState(SPOT).getValue(GiantClamBlock.PEARL) && chances < 100_000);
		}
		int each = chances / grown;
		check(helper, each > 35 && each < 120, each + " chances for a pearl, about 70 expected");
		for (int i = 0; i < 1000; i++) {
			helper.getBlockState(dry).randomTick(helper.getLevel(), helper.absolutePos(dry), helper.getLevel().getRandom());
		}
		helper.assertBlockProperty(dry, GiantClamBlock.PEARL, false);
		helper.succeed();
	}

	@GameTest(structure = FIELD, maxTicks = 60)
	public void aClamShutsWhenSteppedOn(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		basin(helper);
		helper.setBlock(SPOT, clam(true, false));
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SPOT.above());
		pig.setDeltaMovement(Vec3.ZERO);
		helper.succeedWhen(() -> helper.assertBlockProperty(SPOT, GiantClamBlock.OPEN, false));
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

	@GameTest
	public void pearlsAndShellsAreUseful(GameTestHelper helper) {
		ItemStack lamp = craft(helper, 1, 2, ReefContent.PEARL, ReefContent.SCALLOP_SHELL.asItem());
		check(helper, lamp.is(ReefContent.PEARL_LAMP.asItem()) && lamp.getCount() == 1, "made " + lamp);
		for (Block shell : ReefContent.SHELLS) {
			ItemStack meal = craft(helper, 1, 1, shell.asItem());
			check(helper, meal.is(Items.BONE_MEAL) && meal.getCount() == 1, "made " + meal);
		}
		check(helper, ReefContent.PEARL_LAMP.defaultBlockState().getLightEmission() == 12, "the lamp is dark");
		for (Block block : all()) {
			check(helper, block == ReefContent.PEARL_LAMP || block.getStateDefinition().getPossibleStates().stream()
					.allMatch(state -> state.getLightEmission() == 0), name(block) + " shines");
		}
		helper.succeed();
	}
}
