package com.vailor.wilds.plants.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.infrastructure.DrylandContent;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import com.vailor.wilds.plants.infrastructure.WildsTrees;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.LootTable;

/** Guards against the Java registrations and the generated data drifting apart. */
public final class PlantDataTest {
	private static String name(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).getPath();
	}

	private static List<Block> allBlocks() {
		List<Block> blocks = new ArrayList<>(WildsPlants.natural());
		BuiltInRegistries.BLOCK.stream()
				.filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(WildsMod.MOD_ID))
				.filter(b -> b instanceof FlowerPotBlock).forEach(blocks::add);
		WildsTrees.ALL.forEach(wood -> blocks.addAll(wood.blocks()));
		return blocks;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static JsonObject asset(GameTestHelper helper, String path) {
		try (InputStream in = WildsMod.class.getResourceAsStream("/assets/" + WildsMod.MOD_ID + "/" + path)) {
			check(helper, in != null, "missing " + path);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Follows every reference to one of our own models and textures, so a misspelt name fails here and not on screen. */
	private static void checkReferences(GameTestHelper helper, JsonElement json, String from) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(e -> checkReferences(helper, e, from));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				JsonElement value = entry.getValue();
				boolean ours = value.isJsonPrimitive() && value.getAsString().startsWith(WildsMod.MOD_ID + ":");
				String path = ours ? value.getAsString().substring(WildsMod.MOD_ID.length() + 1) : "";
				if (ours && (entry.getKey().equals("model") || entry.getKey().equals("parent"))) {
					checkReferences(helper, asset(helper, "models/" + path + ".json"), path);
				} else if (ours) {
					String texture = "textures/" + path + ".png";
					check(helper, WildsMod.class.getResource("/assets/" + WildsMod.MOD_ID + "/" + texture) != null,
							from + " wants missing " + texture);
				} else {
					checkReferences(helper, value, from);
				}
			});
		}
	}

	@GameTest
	public void everyPlantHasALookANameAndDrops(GameTestHelper helper) {
		JsonObject names = asset(helper, "lang/en_us.json");
		for (Block block : allBlocks()) {
			String name = name(block);
			checkReferences(helper, asset(helper, "blockstates/" + name + ".json"), name);
			check(helper, names.has(block.getDescriptionId()), "no English name for " + name);
			ResourceKey<LootTable> loot = block.getLootTable().orElseThrow();
			check(helper, helper.getLevel().getServer().reloadableRegistries().getLootTable(loot) != LootTable.EMPTY,
					"no loot table for " + name);
		}
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			boolean plantItem = item == WildsPlants.ALOE_LEAF || item == WildsPlants.PRICKLY_PEAR_FRUIT
					|| item == WildsPlants.CRANBERRIES || item == WildsPlants.FOUR_LEAF_CLOVER || WildsPlants.natural().contains(Block.byItem(item))
					|| WildsTrees.ALL.stream().anyMatch(wood -> wood.blocks().contains(Block.byItem(item)));
			if (plantItem) {
				checkReferences(helper, asset(helper, "items/" + id.getPath() + ".json"), id.getPath());
				check(helper, names.has(item.getDescriptionId()), "no English name for " + id);
			}
		}
		check(helper, WildsPlants.natural().size() >= 24, "fewer than 24 plants");
		helper.succeed();
	}

	private static Stream<Holder<PlacedFeature>> features(Holder<Biome> biome) {
		return biome.value().getGenerationSettings().features().stream().flatMap(HolderSet::stream);
	}

	@GameTest
	public void everyPlantGrowsInItsBiomesAndNoOthers(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		List<Identifier> growing = new ArrayList<>(WildsPlants.natural().stream().map(BuiltInRegistries.BLOCK::getKey).toList());
		WildsTrees.ALL.forEach(wood -> growing.add(Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, wood.name())));
		for (Identifier id : growing) {
			ResourceKey<PlacedFeature> feature = ResourceKey.create(Registries.PLACED_FEATURE, id);
			TagKey<Biome> home = TagKey.create(Registries.BIOME, id.withPrefix("grows/"));
			check(helper, biomes.get(home).isPresent() && biomes.getOrThrow(home).size() > 0, id + " has no biome");
			biomes.listElements().forEach(biome -> check(helper,
					features(biome).anyMatch(f -> f.is(feature)) == biome.is(home),
					id + " is in the wrong place: " + biome.key().identifier()));
		}
		helper.succeed();
	}

	@GameTest
	public void onlyVanillaBiomesAreUsed(GameTestHelper helper) {
		helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().forEach(biome ->
				check(helper, !biome.identifier().getNamespace().equals(WildsMod.MOD_ID), "new biome " + biome));
		helper.succeed();
	}

	private static ItemStack craft(ServerLevel level, Item... items) {
		List<ItemStack> grid = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			grid.add(i < items.length ? new ItemStack(items[i]) : ItemStack.EMPTY);
		}
		CraftingInput input = CraftingInput.of(2, 2, grid);
		return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	@GameTest
	public void bloomsMakeTheirDyes(GameTestHelper helper) {
		record Dye(Block plant, Item dye, int count) {
		}
		for (Dye dye : List.of(
				new Dye(WildsPlants.LAVENDER, Items.DYE.purple(), 1), new Dye(WildsPlants.BLUEBELL, Items.DYE.blue(), 1),
				new Dye(WildsPlants.HEATHER, Items.DYE.magenta(), 1), new Dye(WildsPlants.SNOWDROP, Items.DYE.white(), 1),
				new Dye(WildsPlants.EDELWEISS, Items.DYE.white(), 1), new Dye(WildsPlants.DESERT_MARIGOLD, Items.DYE.yellow(), 1),
				new Dye(WildsPlants.MOTH_ORCHID, Items.DYE.pink(), 1), new Dye(WildsPlants.TIGER_ORCHID, Items.DYE.orange(), 1),
				new Dye(WildsPlants.GHOST_PIPE, Items.DYE.lightGray(), 1), new Dye(WildsPlants.FOXGLOVE, Items.DYE.magenta(), 2),
				new Dye(WildsPlants.FIREWEED, Items.DYE.pink(), 2), new Dye(WildsPlants.RED_HOT_POKER, Items.DYE.red(), 2),
				new Dye(WildsPlants.BIRD_OF_PARADISE, Items.DYE.orange(), 2), new Dye(WildsPlants.CATTAIL, Items.DYE.brown(), 1),
				new Dye(WildsPlants.AUTUMN_CATTAIL, Items.DYE.brown(), 1),
				new Dye(WildsPlants.MOSS_CAMPION, Items.DYE.pink(), 1), new Dye(WildsPlants.GORSE, Items.DYE.yellow(), 2),
				new Dye(WildsPlants.DOG_ROSE, Items.DYE.pink(), 2), new Dye(WildsPlants.HYDRANGEA, Items.DYE.lightBlue(), 2),
				new Dye(WildsPlants.LOTUS, Items.DYE.pink(), 1), new Dye(WildsPlants.DUCKWEED, Items.DYE.lime(), 1),
				new Dye(WildsPlants.FLY_AGARIC, Items.DYE.red(), 1), new Dye(WildsPlants.INK_CAP, Items.DYE.black(), 1))) {
			ItemStack made = craft(helper.getLevel(), dye.plant().asItem());
			check(helper, made.is(dye.dye()) && made.getCount() == dye.count(), name(dye.plant()) + " made " + made);
		}
		helper.succeed();
	}

	@GameTest
	public void stewTastesTheSameFromAMooshroomAndACraftingTable(GameTestHelper helper) {
		int flowers = 0;
		for (Block plant : WildsPlants.natural()) {
			if (plant instanceof FlowerBlock flower) {
				ItemStack stew = craft(helper.getLevel(), Items.BOWL, WildsPlants.INK_CAP.asItem(), Items.RED_MUSHROOM, plant.asItem());
				check(helper, stew.is(Items.SUSPICIOUS_STEW), name(plant) + " made " + stew);
				check(helper, flower.getSuspiciousEffects().equals(stew.get(DataComponents.SUSPICIOUS_STEW_EFFECTS)),
						name(plant) + " differs: " + stew.get(DataComponents.SUSPICIOUS_STEW_EFFECTS));
				flowers++;
			}
		}
		check(helper, flowers == 9, "expected 9 small flowers, found " + flowers);
		helper.succeed();
	}

	/** A plant that neither holds water nor is washed away would stop a flood, or lava, like a wall. */
	@GameTest
	public void noPlantDamsWater(GameTestHelper helper) {
		List<Block> plants = new ArrayList<>(allBlocks().stream().filter(block -> block instanceof FlowerPotBlock || block instanceof VegetationBlock).toList());
		plants.addAll(WildsPlants.natural());
		plants.addAll(List.of(DrylandContent.DESERT_LILY, DrylandContent.SAND_VERBENA));
		for (Block plant : plants) {
			check(helper, plant instanceof LiquidBlockContainer || plant.defaultBlockState().is(BlockTags.WASHED_AWAY_BY_FLUIDS), name(plant) + " stops water");
		}
		helper.succeed();
	}

	@GameTest
	public void plantsFollowVanillaRules(GameTestHelper helper) {
		for (Block plant : List.of(WildsPlants.LAVENDER, WildsPlants.FOXGLOVE, WildsPlants.GORSE, WildsPlants.LOTUS)) {
			check(helper, plant.defaultBlockState().is(BlockTags.BEE_ATTRACTIVE), "bees ignore " + name(plant));
		}
		for (Block plant : List.of(WildsPlants.IVY, WildsPlants.HONEYSUCKLE)) {
			check(helper, plant.defaultBlockState().is(BlockTags.CLIMBABLE), "cannot climb " + name(plant));
		}
		for (Block plant : WildsPlants.natural()) {
			check(helper, plant.asItem().components().has(DataComponents.COMPOSTABLE), "cannot compost " + name(plant));
		}
		check(helper, WildsPlants.FOXFIRE.defaultBlockState().getLightEmission() == 6, "foxfire is dark");
		helper.succeed();
	}
}
