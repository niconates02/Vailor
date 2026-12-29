package com.vailor.harvest.infrastructure.cooking;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;

/** What all cooking station recipes share: they live in the cookbook, not in vanilla's recipe book. */
interface StationRecipe<I extends RecipeInput> extends Recipe<I> {
	@Override
	default boolean isSpecial() {
		return true;
	}

	@Override
	default boolean showNotification() {
		return false;
	}

	@Override
	default String group() {
		return "";
	}

	@Override
	default RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.FURNACE_FOOD;
	}
}
