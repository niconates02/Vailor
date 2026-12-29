package com.vailor.household.infrastructure.goods;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.stock.Planner;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jspecify.annotations.Nullable;

/** Recipes as a slip shows them: things laid out on a table. The game says what comes of it. */
public final class Recipes {
	private static final int WIDTH = 3;

	/** What one craft gives, and what is left of what went in. */
	public record Made(ItemStack result, List<ItemStack> left) {
	}

	/** A recipe that really makes something. */
	public static final class Shown {
		private final ServerLevel level;
		private final RecipeAccess book;
		private final CraftingRecipe recipe;
		private final List<String> grid;
		private final ItemStack result;

		private Shown(ServerLevel level, CraftingRecipe recipe, List<String> grid, ItemStack result) {
			this.level = level;
			book = level.recipeAccess();
			this.recipe = recipe;
			this.grid = grid;
			this.result = result;
		}

		/** Data packs may be loaded again while an elf remembers this. */
		public boolean isStillTrue() {
			return level.recipeAccess() == book;
		}

		public ItemStack result() {
			return result.copy();
		}

		/**
		 * @param there what may be used in place of what was drawn, if the same comes of it: any planks for
		 *     sticks, but not birch for an oak door. Never the thing itself: green wool can be dyed green again, for ever
		 */
		public Planner.Order order(int wanted, int have, Collection<String> there) {
			var squares = new ArrayList<List<String>>();
			for (int i = 0; i < grid.size(); i++) {
				if (grid.get(i).isEmpty()) {
					continue;
				}
				var may = new ArrayList<String>();
				may.add(grid.get(i));
				for (String other : there) {
					if (!other.equals(grid.get(i)) && !other.equals(Items.id(result)) && isAsGood(i, other)) {
						may.add(other);
					}
				}
				squares.add(may);
			}
			return new Planner.Order(squares, Items.id(result), result.getCount(), wanted, have);
		}

		private boolean isAsGood(int square, String other) {
			var changed = new ArrayList<>(grid);
			changed.set(square, other);
			// Only this one recipe is asked. All of them, for everything in a larder, would take too long.
			CraftingInput input = input(changed);
			return recipe.matches(input, level) && ItemStack.matches(recipe.assemble(input), result);
		}

		/** @param squares what lies on the squares that are not empty */
		public @Nullable Made make(ServerLevel where, List<String> squares) {
			var laid = new ArrayList<>(grid);
			var next = squares.iterator();
			laid.replaceAll(item -> item.isEmpty() ? item : next.next());
			Made made = lay(where, laid);
			return made != null && ItemStack.isSameItem(made.result, result) ? made : null;
		}
	}

	private Recipes() {
	}

	public static @Nullable Shown read(ServerLevel level, List<String> grid) {
		if (grid.size() != Chore.GRID) {
			return null;
		}
		CraftingInput input = input(grid);
		CraftingRecipe recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(RecipeHolder::value).orElse(null);
		ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.assemble(input);
		return result.isEmpty() ? null : new Shown(level, recipe, grid, result);
	}

	private static CraftingInput input(List<String> grid) {
		return CraftingInput.of(WIDTH, WIDTH, grid.stream().map(Items::stack).toList());
	}

	private static @Nullable Made lay(ServerLevel level, List<String> grid) {
		CraftingInput input = input(grid);
		Optional<RecipeHolder<CraftingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		ItemStack result = recipe.map(found -> found.value().assemble(input)).orElse(ItemStack.EMPTY);
		return result.isEmpty() ? null : new Made(result, recipe.get().value().getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList());
	}
}
