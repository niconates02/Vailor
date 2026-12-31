package com.vailor.wilds.dryland.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.domain.RainBloom;
import com.vailor.wilds.dryland.domain.SaguaroPlan;
import com.vailor.wilds.dryland.infrastructure.DrylandContent;
import com.vailor.wilds.dryland.infrastructure.RainFlowerBlock;
import com.vailor.wilds.dryland.infrastructure.SaguaroBlock;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/** How the plants of the desert behave once they are in the world. */
public final class DrylandTest {
	/** 32 x 8 x 24. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final String RAIN = "vailor_wilds_test:rain";
	private static final String CLEAR = "vailor_wilds_test:clear";
	private static final BlockPos SPOT = new BlockPos(6, 1, 6);

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	/**
	 * Once more, though the environment has done it: while the server waits for the chunks of a test it runs ticks as fast
	 * as it can, and after many thousands of them the shower is over before the test begins.
	 */
	static void letItRain(GameTestHelper helper) {
		helper.getLevel().getServer().setWeatherParameters(0, 100_000, true, false);
	}

	private static List<Block> all() {
		List<Block> blocks = new ArrayList<>(DrylandContent.BARRELS);
		blocks.addAll(DrylandContent.FLOWERS);
		blocks.add(DrylandContent.SAGUARO);
		return blocks;
	}

	private static String name(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).getPath();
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
				if (!value.isJsonPrimitive() || !value.getAsString().startsWith(WildsMod.MOD_ID + ":")) {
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

	private static void ground(GameTestHelper helper, Block block) {
		for (int x = 0; x < 14; x++) {
			for (int z = 0; z < 14; z++) {
				helper.setBlock(x, 0, z, block);
			}
		}
	}

	@GameTest
	public void everythingHasALookANameAPotAndDrops(GameTestHelper helper) {
		JsonObject names = asset(helper, "lang/en_us.json");
		for (Block block : all()) {
			Block pot = BuiltInRegistries.BLOCK.getValue(BuiltInRegistries.BLOCK.getKey(block).withPrefix("potted_"));
			check(helper, pot != Blocks.AIR, "no pot for " + name(block));
			follow(helper, asset(helper, "blockstates/" + name(block) + ".json"), name(block));
			follow(helper, asset(helper, "blockstates/" + name(pot) + ".json"), name(pot));
			follow(helper, asset(helper, "items/" + name(block) + ".json"), name(block));
			check(helper, names.has(block.getDescriptionId()) && names.has(pot.getDescriptionId()), "no name for " + name(block));
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				List<ItemStack> dropped = Block.getDrops(state, helper.getLevel(), helper.absolutePos(SPOT), null, null, ItemStack.EMPTY);
				check(helper, dropped.size() == 1 && dropped.getFirst().is(block.asItem()) && dropped.getFirst().getCount() == 1,
						state + " drops " + dropped);
			}
			LootTable drops = helper.getLevel().getServer().reloadableRegistries().getLootTable(pot.getLootTable().orElseThrow());
			check(helper, drops != LootTable.EMPTY, "no drops for " + name(pot));
		}
		helper.succeed();
	}

	/** Gives the tip of that trunk as many random ticks as it takes to grow one piece more. */
	private static int growOn(GameTestHelper helper, BlockPos foot) {
		var level = helper.getLevel();
		int before = pieces(helper, foot).size();
		for (int ticks = 1; ticks <= 40; ticks++) {
			BlockPos tip = helper.absolutePos(foot);
			while (level.getBlockState(tip.above()).is(DrylandContent.SAGUARO)) {
				tip = tip.above();
			}
			BlockState state = level.getBlockState(tip);
			check(helper, state.isRandomlyTicking(), "the tip does not grow: " + state);
			state.randomTick(level, tip, level.getRandom());
			if (pieces(helper, foot).size() > before) {
				return ticks;
			}
		}
		return 0;
	}

	private static List<BlockPos> pieces(GameTestHelper helper, BlockPos foot) {
		List<BlockPos> found = new ArrayList<>();
		BlockPos from = helper.absolutePos(foot);
		for (BlockPos pos : BlockPos.betweenClosed(from.offset(-2, 0, -2), from.offset(2, 9, 2))) {
			if (helper.getLevel().getBlockState(pos).is(DrylandContent.SAGUARO)) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	private static void isGrown(GameTestHelper helper, BlockPos foot) {
		BlockPos from = helper.absolutePos(foot);
		List<SaguaroBlock.Placed> wanted = SaguaroBlock.grown(from, SaguaroBlock.planFor(from));
		check(helper, pieces(helper, foot).size() == wanted.size(), pieces(helper, foot).size() + " pieces instead of " + wanted.size());
		for (SaguaroBlock.Placed piece : wanted) {
			BlockState state = helper.getLevel().getBlockState(piece.pos());
			check(helper, state.is(DrylandContent.SAGUARO) && state.setValue(SaguaroBlock.AGE, 0) == piece.state(),
					state + " instead of " + piece.state() + " at " + piece.pos());
			check(helper, state.canSurvive(helper.getLevel(), piece.pos()), "a loose piece at " + piece.pos());
		}
	}

	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 60)
	public void aSaguaroGrowsSlowlyFromOneBlockAndRegrowsACutArm(GameTestHelper helper) {
		ground(helper, Blocks.SAND);
		helper.setBlock(SPOT, DrylandContent.SAGUARO);
		BlockPos foot = helper.absolutePos(SPOT);
		SaguaroPlan plan = SaguaroBlock.planFor(foot);
		for (int piece = 1; piece < plan.pieces().size(); piece++) {
			int ticks = growOn(helper, SPOT);
			check(helper, ticks == SaguaroBlock.RIPE + 1, "piece " + piece + " took " + ticks + " random ticks");
		}
		isGrown(helper, SPOT);
		check(helper, growOn(helper, SPOT) == 0, "it grows for ever");

		// Without its bend the whole arm falls, and nothing else does.
		var bend = plan.pieces().stream().filter(p -> p.part() == SaguaroPlan.Part.ELBOW).findFirst().orElseThrow();
		int arm = 1 + plan.arms().getFirst().length();
		helper.getLevel().destroyBlock(foot.offset(bend.x(), bend.y(), bend.z()), true);
		helper.startSequence().thenIdle(10).thenExecute(() -> {
			check(helper, pieces(helper, SPOT).size() == plan.pieces().size() - arm, "left " + pieces(helper, SPOT).size());
			int fallen = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(DrylandContent.SAGUARO.asItem()))
					.mapToInt(ItemStack::getCount).sum();
			check(helper, fallen == arm, fallen + " fell instead of " + arm);
			for (int piece = 0; piece < arm; piece++) {
				check(helper, growOn(helper, SPOT) > 0, "the arm does not come back");
			}
			isGrown(helper, SPOT);
			helper.setBlock(SPOT, Blocks.AIR);
		}).thenIdle(20).thenExecute(() -> check(helper, pieces(helper, SPOT).isEmpty(), "it hangs in the air")).thenSucceed();
	}

	@GameTest(structure = FIELD)
	public void aSaguaroStandsOnSandAndClayAndTakesOneArmPerBlock(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Block soil : List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), Blocks.STONE)) {
			ground(helper, soil);
			helper.setBlock(SPOT, Blocks.AIR);
			put(helper, player, SPOT.below(), Direction.UP);
			check(helper, helper.getBlockState(SPOT).is(DrylandContent.SAGUARO) == (soil != Blocks.STONE), "on " + soil);
		}
		ground(helper, Blocks.SAND);
		put(helper, player, SPOT.below(), Direction.UP);
		put(helper, player, SPOT, Direction.UP);
		BlockPos trunk = SPOT.above();
		put(helper, player, trunk, Direction.EAST);
		put(helper, player, trunk, Direction.WEST);
		helper.assertBlockProperty(trunk.east(), SaguaroBlock.PART, SaguaroBlock.Piecewise.ELBOW);
		helper.assertBlockProperty(trunk, SaguaroBlock.SIDE, SaguaroBlock.Side.EAST);
		helper.assertBlockPresent(Blocks.AIR, trunk.west());
		put(helper, player, trunk.east(), Direction.UP);
		helper.assertBlockProperty(trunk.east().above(), SaguaroBlock.PART, SaguaroBlock.Piecewise.ARM);
		helper.assertBlockProperty(trunk.east(), SaguaroBlock.TIP, false);
		helper.succeed();
	}

	private static void put(GameTestHelper helper, Player player, BlockPos clicked, Direction face) {
		ItemStack stack = new ItemStack(DrylandContent.SAGUARO);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		helper.placeAt(player, stack, clicked, face);
	}

	@GameTest(structure = FIELD, maxTicks = 100)
	public void aBottleOfWaterOpensAFlowerAndItsNeighbours(GameTestHelper helper) {
		ground(helper, Blocks.SAND);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Block flower : DrylandContent.FLOWERS) {
			helper.setBlock(SPOT, flower);
			helper.assertBlockProperty(SPOT, RainFlowerBlock.BLOOM, RainBloom.SHUT);
			player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.STRENGTH));
			helper.useBlock(SPOT, player);
			helper.assertBlockProperty(SPOT, RainFlowerBlock.BLOOM, RainBloom.SHUT);
			player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.WATER));
			helper.useBlock(SPOT, player);
			helper.assertBlockProperty(SPOT, RainFlowerBlock.BLOOM, RainBloom.FRESH);
			check(helper, player.getMainHandItem().is(Items.GLASS_BOTTLE), "holding " + player.getMainHandItem());
		}
		BlockPos other = SPOT.offset(4, 0, 0);
		BlockPos near = other.offset(0, 0, 2);
		helper.setBlock(other, DrylandContent.DESERT_LILY);
		helper.setBlock(near, DrylandContent.DESERT_LILY);
		player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		helper.useBlock(other, player);
		helper.startSequence().thenIdle(60)
				.thenExecute(() -> {
					helper.assertBlockProperty(near, RainFlowerBlock.BLOOM, RainBloom.FRESH);
					helper.assertBlockProperty(other, RainFlowerBlock.BLOOM, RainBloom.FRESH);
				}).thenSucceed();
	}

	@GameTest(structure = FIELD, environment = RAIN, maxTicks = 400)
	public void rainOpensAFlower(GameTestHelper helper) {
		// Deserts, where the tests stand, have no rain. Here it falls a few steps away.
		FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(31, 7, 23)),
				helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
		ground(helper, Blocks.SAND);
		helper.setBlock(SPOT, DrylandContent.SAND_VERBENA);
		BlockPos pos = helper.absolutePos(SPOT);
		letItRain(helper);
		helper.startSequence().thenWaitUntil(() -> check(helper, helper.getLevel().isRaining(), "no rain yet")).thenExecute(() -> {
			helper.getBlockState(SPOT).randomTick(helper.getLevel(), pos, helper.getLevel().getRandom());
			helper.assertBlockProperty(SPOT, RainFlowerBlock.BLOOM, RainBloom.FRESH);
		}).thenSucceed();
	}

	@GameTest(structure = FIELD, environment = CLEAR)
	public void withoutRainItStaysShutAndAnOpenOneShutsInTheEnd(GameTestHelper helper) {
		ground(helper, Blocks.SAND);
		helper.setBlock(SPOT, DrylandContent.DESERT_LILY);
		BlockPos pos = helper.absolutePos(SPOT);
		var level = helper.getLevel();
		for (int i = 0; i < 50; i++) {
			helper.getBlockState(SPOT).randomTick(level, pos, level.getRandom());
		}
		helper.assertBlockProperty(SPOT, RainFlowerBlock.BLOOM, RainBloom.SHUT);
		helper.setBlock(SPOT, DrylandContent.DESERT_LILY.defaultBlockState().setValue(RainFlowerBlock.BLOOM, RainBloom.FRESH));
		int looks = 0;
		while (RainFlowerBlock.isOpen(helper.getBlockState(SPOT)) && looks++ < 2000) {
			helper.getBlockState(SPOT).randomTick(level, pos, level.getRandom());
		}
		check(helper, looks >= 4 && looks < 2000, "shut after " + looks + " looks");
		helper.succeed();
	}

	@GameTest
	public void cactiAndFlowersAreUseful(GameTestHelper helper) {
		var recipes = helper.getLevel().recipeAccess();
		var dyes = java.util.Map.of(DrylandContent.YELLOW_BARREL_CACTUS, "yellow", DrylandContent.PINK_BARREL_CACTUS, "pink",
				DrylandContent.DESERT_LILY, "white", DrylandContent.SAND_VERBENA, "magenta");
		dyes.forEach((block, color) -> {
			CraftingInput one = CraftingInput.of(1, 1, List.of(new ItemStack(block)));
			ItemStack made = recipes.getRecipeFor(RecipeType.CRAFTING, one, helper.getLevel()).orElseThrow().value().assemble(one);
			check(helper, BuiltInRegistries.ITEM.getKey(made.getItem()).getPath().equals(color + "_dye"), name(block) + " makes " + made);
		});
		SingleRecipeInput saguaro = new SingleRecipeInput(new ItemStack(DrylandContent.SAGUARO));
		ItemStack made = recipes.getRecipeFor(RecipeType.SMELTING, saguaro, helper.getLevel()).orElseThrow().value().assemble(saguaro);
		check(helper, BuiltInRegistries.ITEM.getKey(made.getItem()).getPath().equals("green_dye"), "a saguaro makes " + made);
		helper.succeed();
	}
}
