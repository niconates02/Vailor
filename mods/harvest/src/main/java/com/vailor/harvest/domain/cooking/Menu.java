package com.vailor.harvest.domain.cooking;

import static com.vailor.harvest.domain.cooking.Family.*;
import static com.vailor.harvest.domain.cooking.Purpose.*;
import static com.vailor.harvest.domain.cooking.Serving.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Every dish, in cookbook order. What goes into each is in the recipe data files. */
public final class Menu {
	/** What an unknown mix of edible things becomes. */
	public static final String PLAIN_STEW = "plain_stew";

	public static final List<Dish> DISHES = List.of(
			new Dish("flatbread", BREADS, 6, 0.6F, NONE, HAND),
			new Dish("cornbread", BREADS, 7, 0.7F, WORK, HAND),
			new Dish("onion_loaf", BREADS, 8, 0.7F, NONE, HAND),
			new Dish("cheese_rolls", BREADS, 8, 0.8F, WORK, HAND),
			new Dish("seed_loaf", BREADS, 8, 0.7F, TRAVEL, HAND),
			new Dish("chilli_wrap", BREADS, 12, 0.9F, TRAVEL, HAND),
			new Dish("boiled_rice", BREADS, 6, 0.6F, NONE, BOWL),

			new Dish(PLAIN_STEW, SOUPS, 6, 0.6F, NONE, BOWL),
			new Dish("tomato_soup", SOUPS, 10, 0.8F, WARMTH, BOWL),
			new Dish("onion_soup", SOUPS, 11, 0.8F, WARMTH, BOWL),
			new Dish("cabbage_soup", SOUPS, 10, 0.8F, NONE, BOWL),
			new Dish("corn_chowder", SOUPS, 12, 0.8F, COMFORT, BOWL),
			new Dish("chilli_stew", SOUPS, 13, 0.8F, WARMTH, BOWL),
			new Dish("beetroot_broth", SOUPS, 10, 0.8F, WORK, BOWL),
			new Dish("woodland_stew", SOUPS, 11, 0.8F, COMFORT, BOWL),
			new Dish("pumpkin_soup", SOUPS, 10, 0.8F, WARMTH, BOWL),
			new Dish("drovers_stew", SOUPS, 13, 0.8F, WORK, BOWL),
			new Dish("cocoa_braise", SOUPS, 13, 0.8F, COMFORT, BOWL),

			new Dish("apple_pie", PIES, 10, 0.8F, COMFORT, HAND),
			new Dish("berry_pie", PIES, 10, 0.8F, NONE, HAND),
			new Dish("cranberry_pie", PIES, 11, 0.8F, COMFORT, HAND),
			new Dish("meat_pie", PIES, 13, 0.9F, WORK, HAND),
			new Dish("chicken_pie", PIES, 13, 0.9F, TRAVEL, HAND),
			new Dish("cheese_and_onion_pie", PIES, 12, 0.9F, WORK, HAND),

			new Dish("honey_glazed_ham", ROASTS, 14, 0.9F, WORK, HAND),
			new Dish("roast_mutton", ROASTS, 14, 0.9F, COMFORT, HAND),
			new Dish("mushroom_rabbit", ROASTS, 13, 0.9F, WARMTH, HAND),
			new Dish("chilli_chicken", ROASTS, 13, 0.9F, TRAVEL, HAND),
			new Dish("stuffed_cabbage", ROASTS, 12, 0.9F, WARMTH, HAND),
			new Dish("stuffed_potato", ROASTS, 11, 0.8F, COMFORT, HAND),
			new Dish("roast_vegetables", ROASTS, 11, 0.8F, NONE, BOWL),
			new Dish("savanna_skewers", ROASTS, 13, 0.9F, TRAVEL, HAND),
			new Dish("melon_glazed_roast", ROASTS, 13, 0.9F, COMFORT, HAND),
			new Dish("cranberry_glazed_bird", ROASTS, 14, 0.9F, COMFORT, HAND),

			new Dish("fried_egg", BREAKFASTS, 5, 0.6F, NONE, HAND),
			new Dish("fried_bacon", BREAKFASTS, 5, 0.8F, NONE, HAND),
			new Dish("hash_browns", BREAKFASTS, 6, 0.6F, NONE, HAND),
			new Dish("pancakes", BREAKFASTS, 8, 0.6F, COMFORT, HAND),
			new Dish("corn_fritters", BREAKFASTS, 9, 0.7F, TRAVEL, HAND),
			new Dish("omelette", BREAKFASTS, 10, 0.9F, WORK, HAND),
			new Dish("egg_sandwich", BREAKFASTS, 10, 0.8F, TRAVEL, HAND),
			new Dish("rice_porridge", BREAKFASTS, 10, 0.8F, WARMTH, BOWL),
			new Dish("herders_scramble", BREAKFASTS, 11, 0.8F, WORK, HAND),
			new Dish("baked_eggs", BREAKFASTS, 10, 0.8F, WARMTH, BOWL),
			new Dish("full_breakfast", BREAKFASTS, 16, 1.0F, WORK, BOWL),

			new Dish("fried_fish", FISH, 6, 0.7F, NONE, HAND),
			new Dish("fish_cakes", FISH, 9, 0.8F, TRAVEL, HAND),
			new Dish("kelp_rolls", FISH, 8, 0.7F, TRAVEL, HAND),
			new Dish("fish_and_chips", FISH, 13, 0.9F, WORK, BOWL),
			new Dish("salmon_and_rice", FISH, 13, 0.9F, COMFORT, BOWL),
			new Dish("seafood_stew", FISH, 13, 0.9F, WARMTH, BOWL),
			new Dish("reef_curry", FISH, 13, 0.9F, WORK, BOWL),
			new Dish("river_stew", FISH, 13, 0.8F, WARMTH, BOWL),
			new Dish("sea_chowder", FISH, 13, 0.8F, COMFORT, BOWL),
			new Dish("fish_skewers", FISH, 11, 0.8F, TRAVEL, HAND),
			new Dish("leaf_wrapped_fish", FISH, 10, 0.8F, TRAVEL, HAND),
			new Dish("kelp_crusted_fish", FISH, 10, 0.8F, WORK, HAND),
			new Dish("fishermans_pie", FISH, 13, 0.9F, WARMTH, HAND),

			new Dish("honey_biscuits", SWEETS, 4, 0.5F, NONE, HAND),
			new Dish("popcorn", SWEETS, 4, 0.4F, NONE, HAND),
			new Dish("toffee_apple", SWEETS, 7, 0.5F, TRAVEL, HAND),
			new Dish("melon_sorbet", SWEETS, 7, 0.5F, WORK, BOWL),
			new Dish("rice_pudding", SWEETS, 9, 0.7F, COMFORT, BOWL),
			new Dish("chocolate_pudding", SWEETS, 9, 0.7F, COMFORT, BOWL),
			new Dish("carrot_cake", SWEETS, 10, 0.7F, NONE, HAND),

			new Dish("dandelion_tea", DRINKS, 2, 0.4F, COMFORT, BOTTLE),
			new Dish("hot_cocoa", DRINKS, 4, 0.5F, WARMTH, BOTTLE),
			new Dish("mulled_cider", DRINKS, 4, 0.4F, COMFORT, BOTTLE),
			new Dish("berry_cordial", DRINKS, 4, 0.3F, TRAVEL, BOTTLE),
			new Dish("melon_juice", DRINKS, 4, 0.3F, WORK, BOTTLE),
			new Dish("tomato_juice", DRINKS, 5, 0.4F, WORK, BOTTLE),

			new Dish("pickled_onions", PRESERVES, 5, 0.5F, NONE, BOTTLE),
			new Dish("sauerkraut", PRESERVES, 5, 0.5F, NONE, BOTTLE),
			new Dish("berry_jam", PRESERVES, 5, 0.4F, NONE, BOTTLE),
			new Dish("cranberry_sauce", PRESERVES, 5, 0.4F, NONE, BOWL),
			new Dish("jerky", PRESERVES, 6, 0.6F, NONE, HAND),
			new Dish("salt_fish", PRESERVES, 5, 0.6F, NONE, HAND),
			new Dish("dried_tomatoes", PRESERVES, 4, 0.5F, NONE, HAND),
			new Dish("hardtack", PRESERVES, 5, 0.5F, NONE, HAND),
			new Dish("golden_cheese", PRESERVES, 6, 0.7F, NONE, HAND),

			new Dish("harvest_roast", FEASTS, 14, 1.0F, COMFORT, TABLE),
			new Dish("stuffed_pumpkin", FEASTS, 13, 0.9F, WARMTH, TABLE),
			new Dish("fishers_platter", FEASTS, 13, 0.9F, TRAVEL, TABLE),
			new Dish("honey_layer_cake", FEASTS, 9, 0.7F, COMFORT, TABLE));

	private static final Map<String, Dish> BY_ID =
			DISHES.stream().collect(Collectors.toUnmodifiableMap(Dish::id, Function.identity()));

	private Menu() {
	}

	public static Optional<Dish> find(String id) {
		return Optional.ofNullable(BY_ID.get(id));
	}

	public static List<Dish> of(Family family) {
		return DISHES.stream().filter(dish -> dish.family() == family).toList();
	}
}
