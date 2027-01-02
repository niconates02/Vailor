package com.vailor.harvest.gametest;

import static com.vailor.harvest.gametest.HarvestGameTest.login;
import static com.vailor.harvest.gametest.HarvestGameTest.newPlayer;
import static com.vailor.harvest.gametest.HarvestGameTest.survivor;
import static com.vailor.harvest.gametest.KitchenGameTest.ours;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.FeastTable;
import com.vailor.harvest.domain.cooking.Menu;
import com.vailor.harvest.domain.cooking.Purpose;
import com.vailor.harvest.infrastructure.PlayerMeals;
import com.vailor.harvest.infrastructure.Registration;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.cooking.Cooks;
import com.vailor.harvest.infrastructure.cooking.PotRecipe;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.TagValueInput;

/** The whole menu: that it can be made, that it is worth making, and that the cookbook remembers it. */
public final class MenuGameTest {
	private static final Pattern OUR_ID = Pattern.compile("\"" + HarvestMod.MOD_ID + ":(\\w+)\"");
	/** Enough rolls that a one in a hundred drop is all but certain to show. */
	private static final int LOOT_ROLLS = 1500;

	/**
	 * Plays survival on paper: starts with everything vanilla, then adds what the world grows, what
	 * plants and blocks drop and what recipes make, until nothing new turns up.
	 */
	@GameTest(maxTicks = 400)
	public void everythingCanBeReachedInSurvival(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Set<Item> have = vanilla();
		have.addAll(drops(helper, Blocks.SHORT_GRASS.defaultBlockState(), ItemStack.EMPTY));
		for (Block block : blocksInTheWorld(level)) {
			have.addAll(drops(helper, block.defaultBlockState(), new ItemStack(Items.IRON_PICKAXE)));
			// Silk touch or shears only ever give the block itself.
			have.add(block.asItem());
		}
		// The two things other mods have to bring.
		have.add(TestFoods.GOLDEN_MILK);
		have.add(TestFoods.CRANBERRIES);
		makeEverythingPossible(helper, have, true);
		Set<String> missing = new TreeSet<>();
		Registration.items().stream().filter(item -> !have.contains(item)).forEach(item -> missing.add(item.toString()));
		helper.assertTrue(missing.isEmpty(), "cannot be reached in survival: " + missing);
		helper.assertTrue(Registration.items().size() > 130, "the list of items is complete");
		helper.succeed();
	}

	/** Food for hunters and fishers, whatever the biome: no field, wild plant or rock salt needed. */
	@GameTest(maxTicks = 400)
	public void wildDishesNeedOnlyVanillaIngredients(GameTestHelper helper) {
		Set<Item> have = vanilla();
		makeEverythingPossible(helper, have, false);
		for (String dish : List.of("savanna_skewers", "drovers_stew", "herders_scramble", "baked_eggs", "melon_glazed_roast", "cocoa_braise",
				"leaf_wrapped_fish", "river_stew", "fish_skewers", "sea_chowder", "kelp_crusted_fish")) {
			helper.assertTrue(have.contains(ours(dish)), dish + " needs more than vanilla");
		}
		helper.assertFalse(have.contains(ours("tomato_soup")), "the check can tell the difference");
		helper.succeed();
	}

	private static Set<Item> vanilla() {
		Set<Item> items = new HashSet<>();
		BuiltInRegistries.ITEM.stream()
				.filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)).forEach(items::add);
		return items;
	}

	/** Adds all that recipes, and fields if there are any, can make of what is there. */
	private static void makeEverythingPossible(GameTestHelper helper, Set<Item> have, boolean farming) {
		ServerLevel level = helper.getLevel();
		List<Recipe<?>> recipes = level.getServer().getRecipeManager().getRecipes().stream().<Recipe<?>>map(RecipeHolder::value).toList();
		Map<Recipe<?>, List<Item>> results = new java.util.IdentityHashMap<>();
		recipes.forEach(recipe -> results.put(recipe, results(level, recipe)));
		boolean grew = true;
		while (grew) {
			Set<Item> found = new HashSet<>();
			for (Recipe<?> recipe : recipes) {
				if (have.containsAll(needed(recipe)) && recipe.placementInfo().ingredients().stream().allMatch(i -> anyOf(i, have))) {
					found.addAll(results.get(recipe));
				}
			}
			for (Item seed : List.copyOf(have)) {
				if (farming && seed instanceof BlockItem planted && planted.getBlock() instanceof CropBlock crop) {
					found.addAll(drops(helper, crop.getStateForAge(crop.getMaxAge()), ItemStack.EMPTY));
				}
			}
			if (have.contains(CookingContent.HEARTHPOT.asItem())) {
				found.add(ours(Menu.PLAIN_STEW));
			}
			if (have.contains(CookingContent.SKILLET.asItem())) {
				found.add(CookingContent.BURNT_FOOD);
			}
			grew = have.addAll(found);
		}
	}

	/** A recipe whose ingredients also fit another would sometimes give the wrong dish. */
	@GameTest
	public void everyPotRecipeGivesItsOwnDish(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int checked = 0;
		for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
			if (holder.value() instanceof PotRecipe recipe && holder.id().identifier().getNamespace().equals(HarvestMod.MOD_ID)) {
				List<Ingredient> wants = recipe.placementInfo().ingredients();
				List<ItemStack> in = wants.stream().map(want -> new ItemStack(want.items().findFirst().orElseThrow())).toList();
				PotRecipe.Contents contents = new PotRecipe.Contents(in);
				List<String> fitting = level.getServer().getRecipeManager().getRecipes().stream()
						.filter(other -> other.value() instanceof PotRecipe pot && pot.matches(contents, level))
						.map(other -> other.id().identifier().toString()).toList();
				helper.assertValueEqual(fitting, List.of(holder.id().identifier().toString()), "recipes fitting " + in);
				helper.assertTrue(recipe.portions() <= in.size(), "more portions than ingredients: " + holder.id());
				checked++;
			}
		}
		helper.assertTrue(checked >= 20, "pot recipes loaded: " + checked);
		helper.succeed();
	}

	@GameTest
	public void everyDishFeedsAndDoesWhatItsPurposeSays(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		for (Dish dish : Menu.DISHES) {
			ItemStack stack = new ItemStack(ours(dish.id()));
			helper.assertTrue(stack.is(PlayerMeals.GROWS_DULL) == dish.growsDull(), dish.id() + " grows dull");
			helper.assertTrue(stack.is(PlayerMeals.COMFORTING) == (dish.purpose() == Purpose.COMFORT), dish.id() + " comforts");
			if (dish.isFeast()) {
				helper.assertFalse(stack.has(DataComponents.FOOD), "a feast is eaten from the table");
				continue;
			}
			player.removeAllEffects();
			player.getFoodData().setFoodLevel(0);
			ItemStack left = stack.finishUsingItem(helper.getLevel(), player);
			helper.assertValueEqual(player.getFoodData().getFoodLevel(), dish.hunger(), dish.id() + " hunger");
			helper.assertValueEqual(player.getActiveEffects().size(), dish.purpose() == Purpose.NONE ? 0 : 1, dish.id() + " effects");
			Item container = switch (dish.serving()) {
				case BOWL -> Items.BOWL;
				case BOTTLE -> Items.GLASS_BOTTLE;
				default -> Items.AIR;
			};
			helper.assertTrue(left.is(container) || left.isEmpty() && container == Items.AIR, dish.id() + " leaves " + left);
			helper.assertTrue(Cooks.cookbookOf(player).knows(dish.id()), "tasting teaches " + dish.id());
		}
		helper.succeed();
	}

	@GameTest
	public void preservesKeepTheirWorthWhenRepeated(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		for (int i = 0; i < 5; i++) {
			helper.assertValueEqual(HarvestGameTest.eat(player, ours("jerky")), 6, "jerky again");
		}
		helper.assertValueEqual(HarvestGameTest.eat(player, ours("meat_pie")), 13, "first pie");
		helper.assertTrue(HarvestGameTest.eat(player, ours("meat_pie")) < 13, "second pie");
		helper.succeed();
	}

	/** Whoever cooks must never be worse off than whoever puts the same things on a campfire or in a pan, one by one, and eats them. */
	@GameTest
	public void noDishIsWorthLessThanWhatWentIntoIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Map<Item, Making> makings = new HashMap<>();
		Map<Item, List<Making>> all = new HashMap<>();
		for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
			if (holder.id().identifier().getNamespace().equals(HarvestMod.MOD_ID) && holder.value().getType() != CookingContent.CUTTING) {
				JsonObject json = Recipe.DIRECT_CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), holder.value())
						.getOrThrow().getAsJsonObject();
				List<Item> made = results(level, holder.value());
				if (made.size() == 1) {
					JsonObject result = json.getAsJsonObject("result");
					int many = json.has("portions") ? json.get("portions").getAsInt() : result.has("count") ? result.get("count").getAsInt() : 1;
					all.computeIfAbsent(made.getFirst(), item -> new ArrayList<>()).add(new Making(holder.value().placementInfo().ingredients(), many));
				}
			}
		}
		all.forEach((item, ways) -> makings.put(item, ways.getFirst()));
		List<String> poor = new ArrayList<>();
		int checked = 0;
		for (Dish dish : Menu.DISHES) {
			for (Making way : all.getOrDefault(ours(dish.id()), List.of())) {
				float worth = (dish.nourishment().hunger() + dish.nourishment().saturation()) * (dish.isFeast() ? FeastTable.SERVINGS : 1);
				float cost = cost(level, way, makings);
				checked++;
				if (worth < cost - 0.01F) {
					poor.add(dish.id() + " is worth " + worth + " and costs " + cost);
				}
			}
		}
		helper.assertTrue(poor.isEmpty(), poor.toString());
		helper.assertTrue(checked >= Menu.DISHES.size() - 1, "only " + checked + " dishes have a recipe");
		helper.succeed();
	}

	private record Making(List<Ingredient> ingredients, int many) {
	}

	/** What goes into one of it, the best that fits each time. Finished dishes count only where nothing plainer will do. */
	private static float cost(ServerLevel level, Making making, Map<Item, Making> makings) {
		float sum = 0;
		for (Ingredient ingredient : making.ingredients) {
			List<Item> fitting = ingredient.items().map(Holder::value)
					.filter(item -> Set.of(HarvestMod.MOD_ID, Identifier.DEFAULT_NAMESPACE).contains(BuiltInRegistries.ITEM.getKey(item).getNamespace())).toList();
			List<Item> plain = fitting.stream().filter(item -> !isDish(item)).toList();
			sum += (float) (plain.isEmpty() ? fitting : plain).stream().mapToDouble(item -> price(level, item, makings)).max().orElse(0);
		}
		return sum / making.many;
	}

	private static float price(ServerLevel level, Item item, Map<Item, Making> makings) {
		ItemStack stack = new ItemStack(item);
		float eaten = worth(stack);
		if (isDish(item)) {
			return eaten;
		}
		SingleRecipeInput alone = new SingleRecipeInput(stack);
		var recipes = level.getServer().getRecipeManager();
		float cooked = Math.max(recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, alone, level).map(recipe -> worth(recipe.value().assemble(alone))).orElse(0F),
				makings.containsKey(item) ? 0 : recipes.getRecipeFor(CookingContent.FRYING, alone, level).map(recipe -> worth(recipe.value().assemble(alone))).orElse(0F));
		float whole = eaten == 0 && makings.containsKey(item) ? cost(level, makings.get(item), makings) : 0;
		return Math.max(whole, Math.max(eaten, cooked));
	}

	private static boolean isDish(Item item) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return id.getNamespace().equals(HarvestMod.MOD_ID) && Menu.find(id.getPath()).isPresent();
	}

	private static float worth(ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		return food == null ? 0 : food.nutrition() + food.saturation();
	}

	/** Or a few flowers would be as good as a golden apple, and a melon as a beacon. */
	@GameTest
	public void afterOneDrinkTheNextHasToWait(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack tea = new ItemStack(ours("dandelion_tea"), 2);
		tea.finishUsingItem(helper.getLevel(), player);
		for (Dish dish : Menu.DISHES) {
			boolean waits = player.getCooldowns().isOnCooldown(new ItemStack(ours(dish.id())));
			helper.assertTrue(waits == dish.isDrink(), dish.id() + (waits ? " waits" : " does not wait"));
			helper.assertTrue(!dish.isDrink() || dish.helpsForSeconds() < Dish.SECONDS_BETWEEN_DRINKS, dish.id() + " helps all the time");
		}
		helper.succeed();
	}

	/** Reads the shipped files, as this server cannot ask a client. */
	@GameTest
	public void everythingHasANameAModelAndATexture(GameTestHelper helper) {
		JsonObject lang = json("lang/en_us.json");
		List<String> missing = new ArrayList<>();
		for (Item item : Registration.items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (!lang.has(item.getDescriptionId())) {
				missing.add(item.getDescriptionId());
			}
			checkModel(json("items/" + id + ".json").getAsJsonObject("model").get("model").getAsString(), missing);
		}
		BuiltInRegistries.BLOCK.stream().filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(HarvestMod.MOD_ID)).forEach(block -> {
			if (!lang.has(block.getDescriptionId())) {
				missing.add(block.getDescriptionId());
			}
			models(json("blockstates/" + BuiltInRegistries.BLOCK.getKey(block).getPath() + ".json")).forEach(model -> checkModel(model, missing));
		});
		for (Dish dish : Menu.DISHES) {
			for (String key : List.of("dish.vailor_harvest." + dish.id() + ".how", "dish.vailor_harvest." + dish.id() + ".hint")) {
				if (!lang.has(key)) {
					missing.add(key);
				}
			}
		}
		helper.assertTrue(missing.isEmpty(), "missing: " + missing);
		helper.succeed();
	}

	@GameTest
	public void theCookbookFillsInAsYouCookAndSurvivesRelog(GameTestHelper helper) {
		GameProfile profile = new GameProfile(UUID.randomUUID(), "harvest-cook");
		ServerPlayer cook = login(helper, profile);
		String before = open(helper, cook);
		helper.assertTrue(before.contains("dish.vailor_harvest.apple_pie.hint") && !before.contains("dish.vailor_harvest.apple_pie.how"), "a hint first");
		ItemStack pie = new ItemStack(ours("apple_pie"));
		pie.onCraftedBy(cook, 1);
		String after = open(helper, cook);
		helper.assertTrue(after.contains("dish.vailor_harvest.apple_pie.how") && !after.contains("dish.vailor_harvest.apple_pie.hint"), "then the recipe");

		helper.getLevel().getServer().getPlayerList().remove(cook);
		CompoundTag onDisk = helper.getLevel().getServer().getPlayerList().loadPlayerData(cook.nameAndId()).orElseThrow();
		ServerPlayer returned = newPlayer(helper, profile);
		returned.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), onDisk));
		helper.assertTrue(Cooks.cookbookOf(returned).knows("apple_pie"), "remembered after relog");
		helper.succeed();
	}

	static String open(GameTestHelper helper, ServerPlayer reader) {
		reader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookingContent.COOKBOOK));
		reader.gameMode.useItem(reader, helper.getLevel(), reader.getMainHandItem(), InteractionHand.MAIN_HAND);
		WrittenBookContent content = reader.getMainHandItem().get(DataComponents.WRITTEN_BOOK_CONTENT);
		helper.assertTrue(content != null && content.pages().size() > 1 + 10 + Menu.DISHES.size(), "pages");
		return content.pages().toString();
	}

	/** Our blocks in features that some biome really has. */
	private static Set<Block> blocksInTheWorld(ServerLevel level) {
		RegistryOps<JsonElement> ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
		Set<Block> found = new HashSet<>();
		level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(biome ->
				biome.value().getGenerationSettings().features().forEach(step -> step.forEach(placed -> {
					if (placed.unwrapKey().orElseThrow().identifier().getNamespace().equals(HarvestMod.MOD_ID)) {
						String feature = Feature.DIRECT_CODEC.encodeStart(ops, placed.value().feature().value()).getOrThrow().toString();
						ids(feature).forEach(id -> BuiltInRegistries.BLOCK.getOptional(HarvestMod.id(id)).ifPresent(found::add));
					}
				})));
		return found;
	}

	/** What must be to hand beside the ingredients. */
	private static List<Item> needed(Recipe<?> recipe) {
		RecipeType<?> type = recipe.getType();
		if (type == CookingContent.CUTTING) {
			return List.of(CookingContent.CUTTING_BOARD.asItem());
		}
		return type == CookingContent.FRYING ? List.of(CookingContent.SKILLET.asItem())
				: type == CookingContent.BAKING ? List.of(CookingContent.CLAY_OVEN.asItem())
				: type == CookingContent.HEARTHPOT_COOKING ? List.of(CookingContent.HEARTHPOT.asItem()) : List.of();
	}

	private static List<Item> results(ServerLevel level, Recipe<?> recipe) {
		JsonObject json = Recipe.DIRECT_CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), recipe)
				.getOrThrow().getAsJsonObject();
		String made = String.valueOf(json.get("result")) + json.get("results");
		return ids(made).stream().map(KitchenGameTest::ours).toList();
	}

	private static List<String> ids(String text) {
		List<String> ids = new ArrayList<>();
		Matcher matcher = OUR_ID.matcher(text);
		while (matcher.find()) {
			ids.add(matcher.group(1));
		}
		return ids;
	}

	private static boolean anyOf(Ingredient ingredient, Set<Item> have) {
		return ingredient.items().anyMatch(item -> have.contains(item.value()));
	}

	private static Set<Item> drops(GameTestHelper helper, BlockState state, ItemStack tool) {
		Set<Item> dropped = new HashSet<>();
		BlockPos pos = helper.absolutePos(HarvestGameTest.CROP);
		int rolls = state.is(Blocks.SHORT_GRASS) ? LOOT_ROLLS : 20;
		for (int i = 0; i < rolls; i++) {
			Block.getDrops(state, helper.getLevel(), pos, null, null, tool).forEach(stack -> dropped.add(stack.getItem()));
		}
		return dropped;
	}

	private static List<String> models(JsonElement element) {
		List<String> models = new ArrayList<>();
		if (element.isJsonObject()) {
			element.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("model")) {
					models.add(entry.getValue().getAsString());
				} else {
					models.addAll(models(entry.getValue()));
				}
			});
		} else if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(child -> models.addAll(models(child)));
		}
		return models;
	}

	private static void checkModel(String model, List<String> missing) {
		if (!Identifier.parse(model).getNamespace().equals(HarvestMod.MOD_ID)) {
			// The stand under the pots belongs to core.
			if (MenuGameTest.class.getResource("/assets/" + model.replace(":", "/models/") + ".json") == null) {
				missing.add(model);
			}
			return;
		}
		JsonObject textures = json("models/" + Identifier.parse(model).getPath() + ".json").getAsJsonObject("textures");
		textures.entrySet().forEach(entry -> {
			Identifier texture = Identifier.parse(entry.getValue().getAsString());
			if (texture.getNamespace().equals(HarvestMod.MOD_ID)
					&& MenuGameTest.class.getResource("/assets/vailor_harvest/textures/" + texture.getPath() + ".png") == null) {
				missing.add(texture.toString());
			}
		});
	}

	private static JsonObject json(String path) {
		try (InputStream file = MenuGameTest.class.getResourceAsStream("/assets/vailor_harvest/" + path)) {
			if (file == null) {
				throw new IllegalStateException("no file " + path);
			}
			return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(path, e);
		}
	}
}
