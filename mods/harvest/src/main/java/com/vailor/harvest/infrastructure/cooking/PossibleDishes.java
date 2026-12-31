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

	/** Such a dish drops out when nothing in the game is its ingredient, or no loaded recipe can make it. */
	public static List<Dish> from(Collection<RecipeHolder<?>> recipes) {
		Set<Item> made = new HashSet<>();
		for (RecipeHolder<?> holder : recipes) {
			if (!holder.value().placementInfo().isImpossibleToPlace()) {
				if (holder.value() instanceof PotRecipe recipe) {
					made.add(recipe.result().create().getItem());
				} else if (holder.value() instanceof BakingRecipe recipe) {
					made.add(recipe.result().create().getItem());
				}
			}
		}
		return Menu.DISHES.stream().filter(dish -> !CookingContent.isBorrowed(dish)
				|| CookingContent.canBorrowFor(dish) && made.contains(CookingContent.itemOf(dish))).toList();
	}
}
