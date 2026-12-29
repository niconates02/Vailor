package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Menu;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The menu without dishes that wait for an ingredient from a mod that is not here. */
public final class PossibleDishes {
	private PossibleDishes() {
	}

	/** A dish drops out when it has pot recipes and each asks for something no item in the game can be. */
	public static List<Dish> from(Collection<RecipeHolder<?>> recipes) {
		Set<Item> possible = new HashSet<>();
		Set<Item> impossible = new HashSet<>();
		for (RecipeHolder<?> holder : recipes) {
			if (holder.value() instanceof PotRecipe recipe) {
				(recipe.placementInfo().isImpossibleToPlace() ? impossible : possible).add(recipe.result().create().getItem());
			}
		}
		impossible.removeAll(possible);
		return Menu.DISHES.stream().filter(dish -> !impossible.contains(CookingContent.itemOf(dish))).toList();
	}
}
