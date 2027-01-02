package com.vailor.harvest.infrastructure.cooking;

import static com.vailor.harvest.infrastructure.Registration.block;
import static com.vailor.harvest.infrastructure.Registration.blockItem;
import static com.vailor.harvest.infrastructure.Registration.described;
import static com.vailor.harvest.infrastructure.Registration.item;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Menu;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Stations, kitchen goods and every dish on the menu. */
public final class CookingContent {
	private static final int BOWLS_AND_BOTTLES = 16;

	public static final RecipeType<CuttingRecipe> CUTTING = recipeType("cutting");
	public static final RecipeType<PotRecipe> HEARTHPOT_COOKING = recipeType("hearthpot");
	public static final RecipeType<FryingRecipe> FRYING = recipeType("frying");
	public static final RecipeType<BakingRecipe> BAKING = recipeType("baking");

	public static final Block CUTTING_BOARD = station("cutting_board", block("cutting_board", CuttingBoardBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).sound(BlockSoundSets.WOOD).noOcclusion()));
	public static final Block SKILLET = station("skillet", block("skillet", SkilletBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).sound(BlockSoundSets.LANTERN).noOcclusion()));
	public static final Block HEARTHPOT = station("hearthpot", block("hearthpot", HearthpotBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(1.5F).sound(BlockSoundSets.LANTERN).noOcclusion()));
	public static final Block CLAY_OVEN = station("clay_oven", block("clay_oven", ClayOvenBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F)
					.lightLevel(state -> state.getValue(ClayOvenBlock.LIT) ? 10 : 0).sound(BlockSoundSets.STONE).noOcclusion()));

	public static final BlockEntityType<CuttingBoardBlockEntity> CUTTING_BOARD_ENTITY =
			entity("cutting_board", CuttingBoardBlockEntity::new, CUTTING_BOARD);
	public static final BlockEntityType<SkilletBlockEntity> SKILLET_ENTITY = entity("skillet", SkilletBlockEntity::new, SKILLET);
	public static final BlockEntityType<HearthpotBlockEntity> HEARTHPOT_ENTITY =
			entity("hearthpot", HearthpotBlockEntity::new, HEARTHPOT);
	public static final BlockEntityType<ClayOvenBlockEntity> CLAY_OVEN_ENTITY =
			entity("clay_oven", ClayOvenBlockEntity::new, CLAY_OVEN);

	public static final Item FLINT_KNIFE = item("flint_knife", Item::new, described(new Item.Properties().durability(96), "knife"));
	public static final Item IRON_KNIFE = item("iron_knife", Item::new, described(new Item.Properties().durability(320), "knife"));
	public static final Item COOKBOOK = item("cookbook", CookbookItem::new, described(new Item.Properties().stacksTo(1)
			.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.WRITTEN_BOOK_CONTENT, true)), "cookbook"));

	public static final Block ROCK_SALT = block("rock_salt", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PINK).requiresCorrectToolForDrops().strength(1.5F, 3.0F).sound(BlockSoundSets.CALCITE));
	public static final Item ROCK_SALT_ITEM = blockItem("rock_salt", ROCK_SALT, new Item.Properties());

	public static final Item BURNT_FOOD = item("burnt_food", Item::new, described(food(1, 0.1F), "burnt_food"));

	private static final TagKey<Item> GOLDEN_MILK = TagKey.create(Registries.ITEM, HarvestMod.id("golden_milk"));
	private static final TagKey<Item> CRANBERRY = TagKey.create(Registries.ITEM, HarvestMod.id("ingredients/cranberry"));
	/** What only an ingredient from another mod makes possible. Their tags are empty without it. */
	private static final Map<String, TagKey<Item>> BORROWED = Map.of("golden_cheese", GOLDEN_MILK, "cranberry_sauce", CRANBERRY,
			"raw_cranberry_glazed_bird", CRANBERRY, "cranberry_glazed_bird", CRANBERRY,
			"unbaked_cranberry_pie", CRANBERRY, "cranberry_pie", CRANBERRY);

	/** Kitchen goods that are only steps on the way to a dish. */
	private static final List<String> INGREDIENTS = List.of("salt", "flour", "cornmeal", "dough", "corn_dough", "pie_crust", "batter");
	/** Cut or prepared things that can be eaten as they are, if you must. */
	private static final List<String> EDIBLE = List.of("tomato_slices", "chopped_onion", "cabbage_leaves", "grated_potato",
			"pumpkin_slice", "bread_slice", "raw_bacon", "minced_meat", "fish_fillet", "butter", "cheese");
	/** Dishes put together but not yet cooked. */
	private static final List<String> UNCOOKED = List.of("unbaked_onion_loaf", "unbaked_cheese_rolls", "unbaked_seed_loaf",
			"unbaked_apple_pie", "unbaked_berry_pie", "unbaked_cranberry_pie", "unbaked_meat_pie", "unbaked_chicken_pie", "unbaked_cheese_and_onion_pie",
			"unbaked_fishermans_pie", "raw_honey_ham", "raw_mutton_joint", "raw_mushroom_rabbit", "raw_chilli_chicken",
			"raw_stuffed_cabbage", "raw_stuffed_potato", "raw_vegetable_tray", "omelette_mix", "fritter_mix", "raw_fish_cakes",
			"unbaked_honey_biscuits", "unbaked_carrot_cake", "salted_meat", "salted_fish", "unbaked_hardtack",
			"raw_savanna_skewers", "scramble_mix", "unbaked_eggs", "raw_melon_roast", "raw_cranberry_glazed_bird", "raw_leaf_wrapped_fish", "raw_fish_skewers",
			"raw_kelp_crusted_fish");

	static {
		INGREDIENTS.forEach(name -> item(name, Item::new, new Item.Properties()));
		item("cooking_oil", Item::new, new Item.Properties().stacksTo(BOWLS_AND_BOTTLES).craftRemainder(Items.GLASS_BOTTLE));
		EDIBLE.forEach(name -> item(name, Item::new, food(name.equals("cheese") ? 4 : name.equals("bread_slice") ? 2 : 1, 0.3F)));
		UNCOOKED.forEach(name -> item(name, Item::new, new Item.Properties()));
		Menu.DISHES.forEach(CookingContent::dish);
	}

	private CookingContent() {
	}

	public static void register() {
		serializer("cutting", CuttingRecipe.SERIALIZER);
		serializer("hearthpot", PotRecipe.SERIALIZER);
		serializer("frying", FryingRecipe.SERIALIZER);
		serializer("baking", BakingRecipe.SERIALIZER);
	}

	/** The client has no recipes to ask, as {@link PossibleDishes} does, but it has the tags that such dishes wait for. */
	public static boolean isPossible(Item item, HolderLookup.Provider holders) {
		TagKey<Item> borrowed = BORROWED.get(BuiltInRegistries.ITEM.getKey(item).getPath());
		return borrowed == null
				|| holders.lookup(Registries.ITEM).flatMap(items -> items.get(borrowed)).filter(found -> found.size() > 0).isPresent();
	}

	static boolean isBorrowed(Dish dish) {
		return BORROWED.containsKey(dish.id());
	}

	/** Whether any item in the game is what this dish borrows. */
	static boolean canBorrowFor(Dish dish) {
		return BuiltInRegistries.ITEM.get(BORROWED.get(dish.id())).filter(found -> found.size() > 0).isPresent();
	}

	static Item itemOf(Dish dish) {
		return BuiltInRegistries.ITEM.getValue(HarvestMod.id(dish.id()));
	}

	private static void dish(Dish dish) {
		Item.Properties properties = described(new Item.Properties(), DishEffects.tooltip(dish));
		if (dish.isFeast()) {
			FeastBlock table = block(dish.id(), p -> new FeastBlock(dish, p), BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOD).strength(0.5F).sound(BlockSoundSets.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
			item(dish.id(), p -> new BlockItem(table, p) {
				@Override
				public void onCraftedBy(ItemStack stack, Player player) {
					super.onCraftedBy(stack, player);
					Cooks.learn(player, stack);
				}
			}, properties.stacksTo(1).useBlockDescriptionPrefix());
			return;
		}
		properties.food(DishEffects.food(dish), DishEffects.consumable(dish));
		if (dish.isDrink()) {
			properties.component(DataComponents.USE_COOLDOWN, new UseCooldown(Dish.SECONDS_BETWEEN_DRINKS, Optional.of(HarvestMod.id("drinks"))));
		}
		switch (dish.serving()) {
			case BOWL -> properties.stacksTo(BOWLS_AND_BOTTLES).usingConvertsTo(Items.BOWL).craftRemainder(Items.BOWL);
			case BOTTLE -> properties.stacksTo(BOWLS_AND_BOTTLES).usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE);
			default -> {
			}
		}
		item(dish.id(), p -> new Item(p) {
			@Override
			public void onCraftedBy(ItemStack stack, Player player) {
				super.onCraftedBy(stack, player);
				Cooks.learn(player, stack);
			}
		}, properties);
	}

	private static Item.Properties food(int hunger, float richness) {
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(hunger).saturationModifier(richness).build());
	}

	private static Block station(String name, Block block) {
		blockItem(name, block, described(new Item.Properties(), name));
		return block;
	}

	private static <T extends BlockEntity> BlockEntityType<T> entity(String name,
			FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, HarvestMod.id(name),
				FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
	}

	private static <T extends Recipe<?>> RecipeType<T> recipeType(String name) {
		return Registry.register(BuiltInRegistries.RECIPE_TYPE, HarvestMod.id(name), new RecipeType<T>() {
			@Override
			public String toString() {
				return HarvestMod.id(name).toString();
			}
		});
	}

	private static void serializer(String name, RecipeSerializer<?> serializer) {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, HarvestMod.id(name), serializer);
	}
}
